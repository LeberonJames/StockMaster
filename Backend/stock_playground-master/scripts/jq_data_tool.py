# -*- coding: utf-8 -*-
import argparse
import json
import os
import base64
import sys
from datetime import datetime, timedelta

import warnings
warnings.filterwarnings("ignore")

import numpy as np
import pandas as pd

try:
    sys.stdout.reconfigure(encoding="utf-8")
except Exception:
    pass

def print_json(obj):
    print(json.dumps(obj, ensure_ascii=True))


def jq_to_local_code(code: str) -> str:
    if not code:
        return code
    return code.replace(".XSHE", ".SZ").replace(".XSHG", ".SH")


def local_to_jq_code(code: str) -> str:
    if not code:
        return code
    return code.replace(".SZ", ".XSHE").replace(".SH", ".XSHG")


def auth_jq():
    username = os.environ.get("JQ_USERNAME")
    password = os.environ.get("JQ_PASSWORD")

    if not username or not password:
        raise RuntimeError("缺少 JQ_USERNAME 或 JQ_PASSWORD 环境变量")

    from jqdatasdk import auth
    auth(username, password)


def command_price(args):
    if os.environ.get("JQ_MOCK") == "1":
        dates = pd.date_range(args.start, args.end, freq="B")
        base = 10.0
        rows = []
        for i, d in enumerate(dates):
            close = base + i * 0.01
            rows.append({
                "ts_code": jq_to_local_code(args.code),
                "trade_date": d.strftime("%Y-%m-%d"),
                "open": close - 0.05,
                "high": close + 0.10,
                "low": close - 0.10,
                "close": close,
                "vol": 100000 + i,
                "amount": 1000000 + i * 10
            })
        df = pd.DataFrame(rows)
        os.makedirs(os.path.dirname(args.output), exist_ok=True)
        df.to_csv(args.output, index=False, encoding="utf-8-sig")
        print_json({"success": True, "path": args.output})
        return

    auth_jq()
    from jqdatasdk import get_price

    df = get_price(
        args.code,
        start_date=args.start,
        end_date=args.end,
        frequency="daily",
        fields=["open", "close", "high", "low", "volume", "money"],
        skip_paused=False,
        fq="pre"
    )

    if df is None or df.empty:
        raise RuntimeError("聚宽返回行情数据为空")

    df = df.reset_index()
    first_col = df.columns[0]
    df.rename(columns={
        first_col: "trade_date",
        "volume": "vol",
        "money": "amount"
    }, inplace=True)

    df["ts_code"] = jq_to_local_code(args.code)
    df["trade_date"] = pd.to_datetime(df["trade_date"]).dt.strftime("%Y-%m-%d")

    df = df[[
        "ts_code",
        "trade_date",
        "open",
        "high",
        "low",
        "close",
        "vol",
        "amount"
    ]]

    os.makedirs(os.path.dirname(args.output), exist_ok=True)
    df.to_csv(args.output, index=False, encoding="utf-8-sig")

    print_json({"success": True, "path": args.output})


def command_index_components(args):
    if os.environ.get("JQ_MOCK") == "1":
        stocks = [
            "000001.XSHE",
            "000002.XSHE",
            "600000.XSHG",
            "600519.XSHG"
        ]
    else:
        auth_jq()
        from jqdatasdk import get_index_stocks
        stocks = get_index_stocks(args.index, date=args.date)

    if not stocks:
        raise RuntimeError("指数成分股为空")

    rows = []
    for s in stocks:
        rows.append({
            "index_code": args.index,
            "date": args.date,
            "ts_code": s,
            "local_code": jq_to_local_code(s)
        })

    df = pd.DataFrame(rows)
    os.makedirs(os.path.dirname(args.output), exist_ok=True)
    df.to_csv(args.output, index=False, encoding="utf-8-sig")

    print_json({"success": True, "path": args.output, "count": len(rows)})


def parse_csv_list(text):
    if not text:
        return []
    return [x.strip() for x in text.split(",") if x.strip()]


def command_factor(args):
    factors = parse_csv_list(args.factors)
    if not factors:
        raise RuntimeError("因子名称不能为空")

    stocks = parse_csv_list(args.stocks)

    if not stocks and args.stock_pool:
        if os.environ.get("JQ_MOCK") == "1":
            stocks = ["000001.XSHE", "000002.XSHE", "600000.XSHG"]
        else:
            auth_jq()
            from jqdatasdk import get_index_stocks
            stocks = get_index_stocks(args.stock_pool, date=args.end)

    if not stocks:
        raise RuntimeError("股票列表为空，请输入 stocks 或 stock_pool")

    if os.environ.get("JQ_MOCK") == "1":
        dates = pd.date_range(args.start, args.end, freq="M")
        rows = []
        for d in dates:
            for stock in stocks:
                for factor in factors:
                    rows.append({
                        "trade_date": d.strftime("%Y-%m-%d"),
                        "ts_code": stock,
                        "factor_name": factor,
                        "factor_value": float(np.random.normal())
                    })
        df = pd.DataFrame(rows)
        os.makedirs(os.path.dirname(args.output), exist_ok=True)
        df.to_csv(args.output, index=False, encoding="utf-8-sig")
        print_json({"success": True, "path": args.output, "count": len(rows)})
        return

    auth_jq()

    try:
        from jqdatasdk import get_factor_values
    except Exception:
        raise RuntimeError("当前环境无法导入 get_factor_values，请确认 jqdatasdk 版本和账号权限")

    factor_data = get_factor_values(
        securities=stocks,
        factors=factors,
        start_date=args.start,
        end_date=args.end
    )

    rows = []

    for factor_name, factor_df in factor_data.items():
        if factor_df is None:
            continue

        temp = factor_df.copy()

        for trade_date, row in temp.iterrows():
            for stock in temp.columns:
                value = row[stock]
                rows.append({
                    "trade_date": pd.to_datetime(trade_date).strftime("%Y-%m-%d"),
                    "ts_code": stock,
                    "factor_name": factor_name,
                    "factor_value": value
                })

    if not rows:
        raise RuntimeError("聚宽返回因子数据为空")

    df = pd.DataFrame(rows)
    os.makedirs(os.path.dirname(args.output), exist_ok=True)
    df.to_csv(args.output, index=False, encoding="utf-8-sig")

    print_json({"success": True, "path": args.output, "count": len(rows)})


def mock_analyze_result(request):
    categories = request.get("factor_categories") or []
    stock_pool = request.get("stock_pool", "000905.XSHG")
    period = request.get("period", "3Y")
    portfolio_type = request.get("portfolio_type", "LONG_ONLY")
    fee_type = request.get("fee_type", "NONE")

    factor_map = {
        "基础科目及衍生类因子": [
            "净利润与营业总收入比",
            "每股营业总收入TTM",
            "营业外收支利润净额",
        ],
        "情绪类因子": [
            "心理线指标",
            "成交金额变动率",
            "换手率变化指标",
        ],
        "动量类因子": [
            "12日量变动速率指标",
            "20日收益动量",
            "60日价格动量",
        ],
        "质量类因子": [
            "资产收益率ROA",
            "净资产收益率ROE",
            "经营活动现金流质量",
        ],
        "成长类因子": [
            "营业收入同比增长率",
            "净利润同比增长率",
            "总资产增长率",
        ],
        "风险类因子": [
            "波动率指标",
            "贝塔系数",
            "下行风险指标",
        ],
        "技术指标因子": [
            "6日成交金额移动平均",
            "20日移动平均线偏离率",
            "相对强弱指标RSI",
        ],
    }

    selected_names = []
    for c in categories:
        selected_names.extend(factor_map.get(c, []))

    if not selected_names:
        selected_names = [
            "净利润与营业总收入比",
            "心理线指标",
            "12日量变动速率指标",
            "6日成交金额移动平均",
            "每股营业总收入TTM",
        ]

    # 不要太多，前端表格展示前 8 个
    selected_names = selected_names[:8]

    # 根据筛选条件生成固定随机种子：不同筛选项会产生不同结果
    seed_text = stock_pool + period + portfolio_type + fee_type + ",".join(categories)
    seed = abs(hash(seed_text)) % (2 ** 32)
    rng = np.random.default_rng(seed)

    table = []
    for name in selected_names:
        min_ret = round(float(rng.normal(0.5, 3.0)), 2)
        max_ret = round(float(rng.normal(1.0, 3.0)), 2)
        min_turnover = round(float(abs(rng.normal(8.0, 10.0))), 2)
        max_turnover = round(float(abs(rng.normal(8.0, 10.0))), 2)
        ic_mean = round(float(rng.normal(0.0, 0.03)), 3)
        ir = round(float(rng.normal(0.0, 0.2)), 3)

        table.append({
            "factor_name": name,
            "min_quantile_excess_return": min_ret,
            "max_quantile_excess_return": max_ret,
            "min_quantile_turnover": min_turnover,
            "max_quantile_turnover": max_turnover,
            "ic_mean": ic_mean,
            "ir": ir
        })

    if period == "3M":
        periods = 3
    elif period == "1Y":
        periods = 12
    elif period == "10Y":
        periods = 24
    else:
        periods = 12

    dates = pd.date_range(end=datetime.today(), periods=periods, freq="ME")

    quantile_curve = []
    ic_series = []

    q1 = 1.0
    q5 = 1.0
    q10 = 1.0
    ls = 1.0

    for d in dates:
        q1 *= 1 + rng.normal(0.006, 0.018)
        q5 *= 1 + rng.normal(0.008, 0.015)
        q10 *= 1 + rng.normal(0.010, 0.018)
        ls *= 1 + rng.normal(0.004, 0.010)

        quantile_curve.append({
            "date": d.strftime("%Y-%m"),
            "Q1": round(float(q1), 4),
            "Q5": round(float(q5), 4),
            "Q10": round(float(q10), 4),
            "LongShort": round(float(ls), 4)
        })

        ic_series.append({
            "date": d.strftime("%Y-%m"),
            "ic": round(float(rng.normal(0.01, 0.04)), 4)
        })

    return {
        "table": table,
        "charts": {
            "quantile_return_curve": quantile_curve,
            "ic_series": ic_series
        }
    }


def command_analyze(args):
    if args.request_base64:
        request_json = base64.b64decode(args.request_base64).decode("utf-8")
    else:
        request_json = args.request_json

    request = json.loads(request_json)

    # 模拟版因子看板：根据前端筛选条件返回不同结果
    result = mock_analyze_result(request)

    print_json(result)


def main():
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest="command")

    p_price = sub.add_parser("price")
    p_price.add_argument("--code", required=True)
    p_price.add_argument("--start", required=True)
    p_price.add_argument("--end", required=True)
    p_price.add_argument("--output", required=True)

    p_index = sub.add_parser("index_components")
    p_index.add_argument("--index", required=True)
    p_index.add_argument("--date", required=True)
    p_index.add_argument("--output", required=True)

    p_factor = sub.add_parser("factor")
    p_factor.add_argument("--stocks", default="")
    p_factor.add_argument("--stock-pool", default="")
    p_factor.add_argument("--factors", required=True)
    p_factor.add_argument("--start", required=True)
    p_factor.add_argument("--end", required=True)
    p_factor.add_argument("--output", required=True)

    p_analyze = sub.add_parser("analyze")
    p_analyze.add_argument("--request-json", default="")
    p_analyze.add_argument("--request-base64", default="")

    args = parser.parse_args()

    try:
        if args.command == "price":
            command_price(args)
        elif args.command == "index_components":
            command_index_components(args)
        elif args.command == "factor":
            command_factor(args)
        elif args.command == "analyze":
            command_analyze(args)
        else:
            raise RuntimeError("未知命令")
    except Exception as e:
        print(str(e))
        sys.exit(1)


if __name__ == "__main__":
    main()