# -*- coding: utf-8 -*-
import json
import os
import sys
from os import path

from nobody.settings import config
from nobody.utils.utils import read_csv
from nobody.backtest import BackTest
from nobody.reporter import Plotter


class MyBackTest(BackTest):
    def initialize(self):
        self.info("initialize")
        self.has_bought = False
        self.buy_date = None
        self.target_code = "test_code"

    def finish(self):
        self.info("finish")

    def on_tick(self, tick):
        tick_data = self.ctx["tick_data"]

        if not tick_data:
            return

        if self.target_code not in tick_data:
            return

        # 第一次有数据就买入
        if not self.has_bought:
            self.ctx.broker.buy(self.target_code, 1500)
            self.has_bought = True
            self.buy_date = tick
            return

        # 持有满 5 天后卖出
        if self.target_code in self.ctx.broker.position and self.buy_date is not None:
            if (tick - self.buy_date).days >= 5:
                self.ctx.broker.sell_all(self.target_code)


if __name__ == '__main__':
    feed = {}

    stock_data_path = config.get("STOCK_DATA_PATH")
    print("当前使用的历史数据目录:", stock_data_path)

    if not stock_data_path:
        sys.exit("未配置 STOCK_DATA_PATH")

    csv_path = path.join(stock_data_path, "test_code.csv")

    if not path.exists(csv_path):
        sys.exit(f"找不到测试数据文件: {csv_path}")

    hist = read_csv(csv_path)
    feed["test_code"] = hist

    if not feed:
        sys.exit("没有任何历史数据")

    trade_cal = hist.index

    mytest = MyBackTest(feed, trade_cal=trade_cal)
    mytest.start()

    order_lst = mytest.ctx.broker.order_hist_lst

    if not path.exists("report"):
        os.mkdir("report")

    with open("report/order_hist.json", "w", encoding="utf-8") as wf:
        json.dump(order_lst, wf, indent=4, default=str, ensure_ascii=False)

    stats = mytest.stat
    stats.data.to_csv("report/stat.csv", encoding="utf-8-sig")

    print("订单数量:", len(order_lst))
    print("策略收益： {:.3f}%".format(stats.total_returns * 100))
    print("最大回撤率: {:.3f}%".format(stats.max_dropdown * 100))
    print("年化收益: {:.3f}%".format(stats.annual_return * 100))
    print("夏普比率: {:.3f}".format(stats.sharpe))

    plotter = Plotter(feed, stats, order_lst)
    plotter.report("report/report.png")