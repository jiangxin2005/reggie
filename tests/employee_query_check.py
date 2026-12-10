# -*- coding: utf-8 -*-
"""
新增接口自测：
1. 未登录访问受保护接口 -> code 401
2. 管理员登录后，按 ID 查询员工信息 -> code 200
3. 用户验证码登录后，GET /user/info -> code 200
"""
import json
import re
import sys
import urllib.request
import urllib.error
from http.cookiejar import CookieJar

BASE = "http://localhost:8080"
passed = 0
failed = 0


def make_opener():
    jar = CookieJar()
    return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(jar))


def req(opener, method, path, payload=None):
    data = None
    headers = {}
    if payload is not None:
        data = json.dumps(payload).encode("utf-8")
        headers["Content-Type"] = "application/json"
    r = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    with opener.open(r, timeout=10) as resp:
        return json.loads(resp.read().decode("utf-8"))


def check(name, actual, expect):
    global passed, failed
    if actual == expect:
        passed += 1
        print(f"[PASS] {name}")
    else:
        failed += 1
        print(f"[FAIL] {name} -> 实际 {actual!r}，期望 {expect!r}")


def main():
    # 1. 未登录访问按 ID 查员工，期望 401
    anon = make_opener()
    r = req(anon, "GET", "/admin/employee/1")
    check("未登录查员工 -> 401", r.get("code"), 401)

    # 2. 未登录访问 /user/info，期望 401
    r = req(anon, "GET", "/user/info")
    check("未登录访问 /user/info -> 401", r.get("code"), 401)

    # 3. 管理员登录
    admin = make_opener()
    r = req(admin, "POST", "/employee/login", {"username": "admin", "password": "123456"})
    check("管理员登录 -> 200", r.get("code"), 200)

    # 4. 登录后按 ID 查员工（id=1）
    r = req(admin, "GET", "/admin/employee/1")
    check("登录后按 ID 查员工 -> 200", r.get("code"), 200)
    check("返回员工 id 为 1", (r.get("data") or {}).get("id"), "1")

    # 5. 用户端：发送验证码 -> 验证码登录 -> /user/info
    phone = "13700000000"
    user_op = make_opener()
    r = req(user_op, "POST", "/user/sendMsg", {"phone": phone})
    check("用户发送验证码 -> 200/1", r.get("code") in (200, 1), True)
    m = re.search(r"验证码：(\d{6})", r.get("data", "") or "")
    if not m:
        print("[FAIL] 未解析到 6 位验证码")
        sys.exit(1)
    code = m.group(1)

    r = req(user_op, "POST", "/user/login", {"phone": phone, "code": code})
    check("用户验证码登录 -> 200", r.get("code"), 200)

    r = req(user_op, "GET", "/user/info")
    check("登录后 /user/info 成功", r.get("code") in (200, 1), True)

    print(f"\n合计：通过 {passed} 项，失败 {failed} 项")
    sys.exit(0 if failed == 0 else 1)


if __name__ == "__main__":
    try:
        main()
    except urllib.error.URLError as e:
        print("无法连接服务，请先启动项目：", e)
        sys.exit(2)
