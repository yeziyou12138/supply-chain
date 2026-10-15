# -*- coding: utf-8 -*-
"""并发测试：库存10，20个请求同时买1件，验证FOR UPDATE不超卖"""
import json
import threading
import urllib.request

BASE = "http://localhost:8080"
success = 0
fail = 0
lock = threading.Lock()

def login():
    data = json.dumps({"username": "lisi", "password": "123456"}).encode("utf-8")
    req = urllib.request.Request(BASE + "/user/login", data=data,
                                 headers={"Content-Type": "application/json;charset=utf-8"})
    resp = json.loads(urllib.request.urlopen(req).read().decode("utf-8"))
    return resp["data"]

def buy(token, i):
    global success, fail
    body = json.dumps({"productId": 6, "quantity": 1}).encode("utf-8")
    req = urllib.request.Request(BASE + "/stock/out", data=body, method="POST",
                                 headers={"Authorization": token,
                                           "Content-Type": "application/json;charset=utf-8"})
    resp = json.loads(urllib.request.urlopen(req).read().decode("utf-8"))
    with lock:
        if resp["code"] == 1:
            success += 1
        else:
            fail += 1

def main():
    token = login()
    threads = [threading.Thread(target=buy, args=(token, i)) for i in range(20)]
    for t in threads:
        t.start()
    for t in threads:
        t.join()
    print("SUCCESS=", success)
    print("FAIL=", fail)
    print("TOTAL=", success + fail)

if __name__ == "__main__":
    main()
