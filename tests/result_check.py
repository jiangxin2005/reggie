# -*- coding: utf-8 -*-
"""
TASK 01 三条必跑用例：
1. 正确账号 -> code 200
2. 错误密码 -> code 4001
3. 空用户名 -> code 400
"""
import json
import urllib.request

BASE = "http://localhost:8080"


def post(path, payload):
    body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
    req = urllib.request.Request(
        BASE + path,
        data=body,
        headers={"Content-Type": "application/json;charset=utf-8"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=10) as resp:
        return json.loads(resp.read().decode("utf-8"))


def main():
    cases = []

    # 1. 正确账号密码
    ok = post("/employee/login", {"username": "admin", "password": "123456"})
    cases.append(("正确账号 -> 200", ok.get("code") == 200, ok))

    # 2. 错误密码
    wrong = post("/employee/login", {"username": "admin", "password": "wrong-pass-000"})
    cases.append(("错误密码 -> 4001", wrong.get("code") == 4001, wrong))

    # 3. 空用户名
    empty = post("/employee/login", {"username": "", "password": "123456"})
    cases.append(("空用户名 -> 400", empty.get("code") == 400, empty))

    passed = 0
    for name, passed_flag, body in cases:
        status = "PASS" if passed_flag else "FAIL"
        if passed_flag:
            passed += 1
        print(f"[{status}] {name}  响应={body}")

    print(f"\n合计 {passed}/{len(cases)} 通过")
    raise SystemExit(0 if passed == len(cases) else 1)


if __name__ == "__main__":
    main()
