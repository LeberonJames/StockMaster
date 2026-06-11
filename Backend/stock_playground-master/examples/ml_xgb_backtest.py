# -*- coding: utf-8 -*-
"""
本地版 XGBClassifier 滚动学习回测脚本：每日净值版

使用方式：
python examples/ml_xgb_backtest.py F:/bishe/Backend/stock_playground-master/data/ml_xgb_factor_price_data.csv

CSV字段要求：
trade_date,ts_code,open,high,low,close,vol,amount,liquidity,VDIFF,VEMA26,money_flow_20
"""

import os
import sys
import math
import warnings
import traceback

import numpy as np
import pandas as pd

from xgboost import XGBClassifier

warnings.filterwarnings("ignore")


# =========================
# 参数区
# =========================

FACTOR_LIST = [
    "liquidity",
    "VDIFF",
    "VEMA26",
    "money_flow_20"
]

# 你现在数据约250个交易日，120天训练窗口比较稳
TRAIN_DAYS = 120

# 每20个交易日调仓一次
ROLL_DAYS = 20

# 每次选前10只股票
STOCK_NUM = 10

# 初始资金
INITIAL_CASH = 1000000.0

# 单边手续费
COMMISSION_RATE = 0.0003

# 最低手续费
MIN_COMMISSION = 5.0

# 印花税，卖出时收
STAMP_TAX_RATE = 0.001


# =========================
# 数据读取
# =========================

def load_data(csv_path):
    if not os.path.exists(csv_path):
        raise FileNotFoundError("CSV文件不存在: {}".format(csv_path))

    df = pd.read_csv(csv_path)

    required_cols = [
                        "trade_date",
                        "ts_code",
                        "open",
                        "high",
                        "low",
                        "close",
                        "vol",
                        "amount",
                    ] + FACTOR_LIST

    missing_cols = [col for col in required_cols if col not in df.columns]
    if missing_cols:
        raise ValueError("CSV缺少必要字段: {}".format(missing_cols))

    df["trade_date"] = pd.to_datetime(df["trade_date"])
    df["ts_code"] = df["ts_code"].astype(str).str.strip()

    numeric_cols = [
                       "open",
                       "high",
                       "low",
                       "close",
                       "vol",
                       "amount",
                   ] + FACTOR_LIST

    for col in numeric_cols:
        df[col] = pd.to_numeric(df[col], errors="coerce")

    df = df.dropna(subset=["trade_date", "ts_code", "close"] + FACTOR_LIST)
    df = df.sort_values(["trade_date", "ts_code"]).reset_index(drop=True)

    return df


def get_trade_dates(df):
    return sorted(df["trade_date"].unique())


def get_price_map(df, date):
    one_day = df[df["trade_date"] == date][["ts_code", "close"]]
    return dict(zip(one_day["ts_code"], one_day["close"]))


# =========================
# 费用和资产计算
# =========================

def calc_fee(value, is_sell=False):
    commission = max(value * COMMISSION_RATE, MIN_COMMISSION)
    stamp_tax = value * STAMP_TAX_RATE if is_sell else 0.0
    return commission + stamp_tax


def calc_total_asset(cash, positions, price_map):
    stock_value = 0.0

    for code, shares in positions.items():
        price = price_map.get(code)

        if price is not None and not pd.isna(price) and price > 0:
            stock_value += shares * price

    return cash + stock_value


def calc_stock_value(positions, price_map):
    stock_value = 0.0

    for code, shares in positions.items():
        price = price_map.get(code)

        if price is not None and not pd.isna(price) and price > 0:
            stock_value += shares * price

    return stock_value


# =========================
# 机器学习训练和选股
# =========================

def build_train_data(df, train_dates):
    """
    构造训练集。

    模仿聚宽原策略：
    1. 在训练窗口内，每隔 ROLL_DAYS 取一个样本日期；
    2. 取该日期的因子；
    3. 用下一个样本日期的 close 计算未来收益 pchg；
    4. 取收益前30%和后30%的股票；
    5. 高于均值的 label = 1，否则 label = 0。
    """
    train_data_list = []

    if len(train_dates) < ROLL_DAYS * 2:
        return pd.DataFrame()

    sample_dates = train_dates[::ROLL_DAYS]

    for i in range(len(sample_dates) - 1):
        start_date = sample_dates[i]
        end_date = sample_dates[i + 1]

        start_df = df[df["trade_date"] == start_date][
            ["ts_code", "close"] + FACTOR_LIST
            ].copy()

        end_df = df[df["trade_date"] == end_date][
            ["ts_code", "close"]
        ].copy()

        if start_df.empty or end_df.empty:
            continue

        merged = pd.merge(
            start_df,
            end_df,
            on="ts_code",
            how="inner",
            suffixes=("_start", "_end")
        )

        if merged.empty:
            continue

        merged["pchg"] = merged["close_end"] / merged["close_start"] - 1
        merged = merged.replace([np.inf, -np.inf], np.nan)
        merged = merged.dropna(subset=FACTOR_LIST + ["pchg"])

        if len(merged) < 10:
            continue

        merged = merged.sort_values("pchg", ascending=False)

        n = len(merged)
        top_n = int(n * 0.3)
        bottom_start = int(n * 0.7)

        if top_n <= 0 or bottom_start >= n:
            continue

        top_part = merged.iloc[:top_n]
        bottom_part = merged.iloc[bottom_start:]

        train_part = pd.concat([top_part, bottom_part], ignore_index=True)

        avg_return = train_part["pchg"].mean()
        train_part["label"] = (train_part["pchg"] > avg_return).astype(int)

        train_data_list.append(train_part)

    if not train_data_list:
        return pd.DataFrame()

    train_data = pd.concat(train_data_list, ignore_index=True)
    train_data = train_data.dropna(subset=FACTOR_LIST + ["label"])

    return train_data


def train_and_select_stocks(df, current_date, train_dates):
    train_data = build_train_data(df, train_dates)

    if train_data.empty:
        print("训练集为空，跳过日期：{}".format(pd.to_datetime(current_date).date()))
        return []

    X_train = train_data[FACTOR_LIST]
    y_train = train_data["label"]

    if y_train.nunique() < 2:
        print("训练标签只有一种，跳过日期：{}".format(pd.to_datetime(current_date).date()))
        return []

    model = XGBClassifier(
        n_estimators=80,
        max_depth=3,
        learning_rate=0.05,
        subsample=0.9,
        colsample_bytree=0.9,
        eval_metric="logloss",
        random_state=42,
        n_jobs=1
    )

    model.fit(X_train, y_train)

    current_df = df[df["trade_date"] == current_date].copy()
    current_df = current_df.dropna(subset=FACTOR_LIST + ["close"])

    if current_df.empty:
        return []

    X_test = current_df[FACTOR_LIST]
    current_df["score"] = model.predict_proba(X_test)[:, 1]

    target_df = current_df.sort_values("score", ascending=False).head(STOCK_NUM)

    return target_df["ts_code"].tolist()


# =========================
# 调仓交易
# =========================

def sell_all_positions(cash, positions, price_map, trade_date):
    trade_records = []

    for code, shares in list(positions.items()):
        price = price_map.get(code)

        if price is None or pd.isna(price) or price <= 0:
            continue

        value = shares * price
        fee = calc_fee(value, is_sell=True)
        cash += value - fee

        trade_records.append({
            "trade_date": pd.to_datetime(trade_date).strftime("%Y-%m-%d"),
            "ts_code": code,
            "action": "SELL",
            "price": price,
            "shares": shares,
            "value": value,
            "fee": fee
        })

    positions.clear()

    return cash, positions, trade_records


def buy_target_stocks(cash, target_list, price_map, trade_date):
    positions = {}
    trade_records = []

    available_targets = []

    for code in target_list:
        price = price_map.get(code)

        if price is not None and not pd.isna(price) and price > 0:
            available_targets.append(code)

    if not available_targets:
        return cash, positions, trade_records

    each_value = cash / len(available_targets)

    for code in available_targets:
        price = price_map.get(code)

        # A股一手100股
        shares = int(each_value / price / 100) * 100

        if shares <= 0:
            continue

        value = shares * price
        fee = calc_fee(value, is_sell=False)
        total_cost = value + fee

        if cash >= total_cost:
            positions[code] = shares
            cash -= total_cost

            trade_records.append({
                "trade_date": pd.to_datetime(trade_date).strftime("%Y-%m-%d"),
                "ts_code": code,
                "action": "BUY",
                "price": price,
                "shares": shares,
                "value": value,
                "fee": fee
            })

    return cash, positions, trade_records


def rebalance(df, current_date, train_dates, cash, positions):
    price_map = get_price_map(df, current_date)

    before_asset = calc_total_asset(cash, positions, price_map)

    print("\n========== 调仓日：{} ==========".format(pd.to_datetime(current_date).date()))
    print("调仓前总资产：{:.2f}".format(before_asset))

    target_list = train_and_select_stocks(df, current_date, train_dates)

    print("选股数量：", len(target_list))
    print("目标股票：", target_list[:10])

    cash, positions, sell_records = sell_all_positions(cash, positions, price_map, current_date)
    cash, positions, buy_records = buy_target_stocks(cash, target_list, price_map, current_date)

    after_asset = calc_total_asset(cash, positions, price_map)

    print("调仓后总资产：{:.2f}".format(after_asset))
    print("现金：{:.2f}".format(cash))
    print("持仓数量：{}".format(len(positions)))

    trade_records = sell_records + buy_records

    return cash, positions, trade_records


# =========================
# 指标计算
# =========================

def calculate_metrics(asset_df):
    if asset_df.empty:
        return {
            "total_return": 0.0,
            "annual_return": 0.0,
            "max_drawdown": 0.0,
            "sharpe": 0.0
        }

    asset_df = asset_df.copy()
    asset_df["daily_return"] = asset_df["total_asset"].pct_change().fillna(0)

    start_asset = asset_df["total_asset"].iloc[0]
    end_asset = asset_df["total_asset"].iloc[-1]

    total_return = end_asset / start_asset - 1

    days = len(asset_df)

    if days > 1:
        annual_return = (1 + total_return) ** (252 / days) - 1
    else:
        annual_return = 0.0

    cummax = asset_df["total_asset"].cummax()
    drawdown = asset_df["total_asset"] / cummax - 1
    max_drawdown = drawdown.min()

    std = asset_df["daily_return"].std()

    if std is not None and std != 0 and not pd.isna(std):
        sharpe = asset_df["daily_return"].mean() / std * math.sqrt(252)
    else:
        sharpe = 0.0

    return {
        "total_return": total_return,
        "annual_return": annual_return,
        "max_drawdown": max_drawdown,
        "sharpe": sharpe
    }


# =========================
# 主回测流程
# =========================

def run_backtest(csv_path):
    print("正在读取数据：", csv_path)

    df = load_data(csv_path)

    print("数据读取完成")
    print("数据行数：", len(df))
    print("股票数量：", df["ts_code"].nunique())
    print("交易日数量：", df["trade_date"].nunique())
    print("日期范围：{} 至 {}".format(
        df["trade_date"].min().date(),
        df["trade_date"].max().date()
    ))

    trade_dates = get_trade_dates(df)

    if len(trade_dates) <= TRAIN_DAYS + ROLL_DAYS:
        raise ValueError(
            "交易日数量不足，当前只有 {} 个交易日，至少需要大于 {} 个交易日".format(
                len(trade_dates),
                TRAIN_DAYS + ROLL_DAYS
            )
        )

    cash = INITIAL_CASH
    positions = {}

    asset_records = []
    all_trade_records = []

    # 从训练窗口之后开始，每天记录净值；每 ROLL_DAYS 个交易日调仓一次
    rebalance_index_set = set(range(TRAIN_DAYS, len(trade_dates), ROLL_DAYS))

    for idx in range(TRAIN_DAYS, len(trade_dates)):
        current_date = trade_dates[idx]
        price_map = get_price_map(df, current_date)

        # 到调仓日就训练模型并调仓
        if idx in rebalance_index_set:
            train_dates = trade_dates[idx - TRAIN_DAYS:idx]
            cash, positions, trade_records = rebalance(
                df,
                current_date,
                train_dates,
                cash,
                positions
            )
            all_trade_records.extend(trade_records)

        # 每天记录净值
        stock_value = calc_stock_value(positions, price_map)
        total_asset = cash + stock_value

        asset_records.append({
            "trade_date": pd.to_datetime(current_date).strftime("%Y-%m-%d"),
            "cash": cash,
            "stock_value": stock_value,
            "total_asset": total_asset,
            "position_count": len(positions)
        })

    asset_df = pd.DataFrame(asset_records)
    trade_df = pd.DataFrame(all_trade_records)

    metrics = calculate_metrics(asset_df)

    print("\n========== 回测结果 ==========")
    print("总收益率：{:.2%}".format(metrics["total_return"]))
    print("年化收益率：{:.2%}".format(metrics["annual_return"]))
    print("最大回撤：{:.2%}".format(metrics["max_drawdown"]))
    print("夏普比率：{:.4f}".format(metrics["sharpe"]))

    output_dir = os.path.dirname(os.path.abspath(csv_path))

    result_file = os.path.join(output_dir, "ml_xgb_backtest_result.csv")
    trade_file = os.path.join(output_dir, "ml_xgb_trade_records.csv")
    summary_file = os.path.join(output_dir, "ml_xgb_summary.txt")

    asset_df.to_csv(result_file, index=False, encoding="utf-8-sig")
    trade_df.to_csv(trade_file, index=False, encoding="utf-8-sig")

    with open(summary_file, "w", encoding="utf-8") as f:
        f.write("XGBClassifier滚动学习回测结果\n")
        f.write("================================\n")
        f.write("数据文件：{}\n".format(csv_path))
        f.write("数据行数：{}\n".format(len(df)))
        f.write("股票数量：{}\n".format(df["ts_code"].nunique()))
        f.write("交易日数量：{}\n".format(df["trade_date"].nunique()))
        f.write("日期范围：{} 至 {}\n".format(
            df["trade_date"].min().date(),
            df["trade_date"].max().date()
        ))
        f.write("训练窗口：{}个交易日\n".format(TRAIN_DAYS))
        f.write("滚动周期：{}个交易日\n".format(ROLL_DAYS))
        f.write("持仓数量：{}只\n".format(STOCK_NUM))
        f.write("\n")
        f.write("总收益率：{:.2%}\n".format(metrics["total_return"]))
        f.write("年化收益率：{:.2%}\n".format(metrics["annual_return"]))
        f.write("最大回撤：{:.2%}\n".format(metrics["max_drawdown"]))
        f.write("夏普比率：{:.4f}\n".format(metrics["sharpe"]))

    print("\n结果文件已生成：")
    print(result_file)
    print(trade_file)
    print(summary_file)

    return {
        "asset_file": result_file,
        "trade_file": trade_file,
        "summary_file": summary_file,
        "metrics": metrics
    }


if __name__ == "__main__":
    try:
        if len(sys.argv) < 2:
            print("用法：")
            print("python examples/ml_xgb_backtest.py <csv文件路径>")
            sys.exit(1)

        csv_path = sys.argv[1]
        run_backtest(csv_path)

    except Exception as e:
        print("\n回测失败：", str(e))
        traceback.print_exc()
        sys.exit(1)