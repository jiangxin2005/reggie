"""注册登录接口自测脚本（仅用标准库，无需安装 requests）

覆盖：员工登录/注册/退出、用户注册、密码强度校验、密码登录、
      随机验证码登录、5 分钟内失败 5 次锁定、未登录拦截。

用法：先启动 Spring Boot 项目，再执行
    python tests/api_test.py
"""
import json
import random
import re
import sys
import urllib.request
import urllib.error
from http.cookiejar import CookieJar

BASE = "http://localhost:8080"

cookiejar = CookieJar()
opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(cookiejar))

passed = 0
failed = 0


def post(path, payload):
    data = json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(BASE + path, data=data,
                                 headers={"Content-Type": "application/json"}, method="POST")
    with opener.open(req, timeout=10) as r:
        return json.loads(r.read().decode("utf-8"))


def get(path):
    req = urllib.request.Request(BASE + path, method="GET")
    with opener.open(req, timeout=10) as r:
        return json.loads(r.read().decode("utf-8"))


def check(name, actual, expect):
    global passed, failed
    if actual == expect:
        passed += 1
        print(f"[PASS] {name}")
    else:
        failed += 1
        print(f"[FAIL] {name} -> 实际 {actual!r}，期望 {expect!r}")


def check_contains(name, text, keyword):
    """断言 text 中包含 keyword，用于带剩余次数后缀的提示语"""
    global passed, failed
    text = text or ""
    if keyword in text:
        passed += 1
        print(f"[PASS] {name}")
    else:
        failed += 1
        print(f"[FAIL] {name} -> 实际 {text!r}，期望包含 {keyword!r}")


def main():
    global passed, failed
    # 每次运行使用不同的账号，避免和上次测试数据冲突
    rnd = str(random.randint(10000000, 99999999))
    emp_user = "emp" + rnd[:6]
    lock_user = "lock" + rnd[:6]
    phone_a = "137" + rnd
    phone_b = "139" + rnd
    phone_c = "135" + rnd
    phone_d = "133" + rnd
    phone_unregistered = "136" + rnd

    # 1. 未登录访问受保护接口
    r = get("/employee/current")
    check("未登录访问 /employee/current 被拦截", r.get("msg"), "NOTLOGIN")

    # 2. 员工登录：账号不存在（失败会计数，提示带剩余次数）
    r = post("/employee/login", {"username": "nobody_xyz", "password": "123456"})
    check("员工登录-账号不存在", r.get("code"), 4001)
    check_contains("账号不存在提示", r.get("msg"), "账号不存在")

    # 3. 员工登录：密码错误
    r = post("/employee/login", {"username": "admin", "password": "wrongpwd"})
    check("员工登录-密码错误", r.get("code"), 4001)
    check_contains("密码错误提示", r.get("msg"), "密码错误")
    check_contains("密码错误提示带剩余次数", r.get("msg"), "还可尝试")

    # 4. 员工登录：正确，成功后失败计数清零
    r = post("/employee/login", {"username": "admin", "password": "123456"})
    check("员工登录-admin/123456 成功", r.get("code"), 200)
    check("登录后返回的员工姓名", r.get("data", {}).get("name"), "管理员")
    check("返回结果不包含密码", "password" in (r.get("data") or {}), False)

    r = get("/employee/current")
    check("登录后访问 /employee/current", (r.get("code"), r.get("data", {}).get("username")), (1, "admin"))

    # 5. 员工注册
    r = post("/employee/register", {
        "username": emp_user, "name": "测试员工", "phone": phone_a, "password": "Abc@12345", "sex": "男"
    })
    check("员工注册", r.get("code"), 1)
    r = post("/employee/register", {
        "username": emp_user, "name": "测试员工", "phone": phone_a, "password": "Abc@12345"
    })
    check("员工注册-账号重复", r.get("code"), 0)
    r = post("/employee/register", {"username": "ab", "name": "x", "phone": phone_a, "password": "Abc@12345"})
    check("员工注册-账号过短", (r.get("code"), r.get("msg")), (0, "登录账号不能少于 3 位"))

    # 5.1 员工注册时的密码强度校验
    r = post("/employee/register", {"username": "weak" + rnd[:5], "name": "x", "phone": phone_a, "password": "abc@1234"})
    check("员工注册-缺少大写字母", (r.get("code"), r.get("msg")), (0, "密码需包含至少 1 个大写字母"))
    r = post("/employee/register", {"username": "weak" + rnd[:5], "name": "x", "phone": phone_a, "password": "Abcd1234"})
    check("员工注册-缺少特殊字符", (r.get("code"), r.get("msg")), (0, "密码需包含至少 1 个特殊字符（如 @ # $ ! %）"))

    # 6. 员工退出
    r = post("/employee/logout", {})
    check("员工退出", r.get("code"), 1)
    r = get("/employee/current")
    check("退出后访问 /employee/current 被拦截", r.get("msg"), "NOTLOGIN")

    # 7. 用户注册与密码强度
    phone = phone_b
    r = post("/user/register", {"phone": phone, "name": "小明", "password": "User@1234"})
    check("用户注册", r.get("code"), 1)
    r = post("/user/register", {"phone": phone, "name": "小明", "password": "User@1234"})
    check("用户注册-手机号重复", r.get("code"), 0)
    r = post("/user/register", {"phone": "123", "password": "User@1234"})
    check("用户注册-手机号格式错误", (r.get("code"), r.get("msg")), (0, "请输入正确的手机号"))

    r = post("/user/register", {"phone": phone_d, "password": "123"})
    check("用户注册-长度不足 8 位", (r.get("code"), r.get("msg")), (0, "密码长度不能少于 8 位"))
    r = post("/user/register", {"phone": phone_d, "password": "abc@1234"})
    check("用户注册-缺少大写字母", (r.get("code"), r.get("msg")), (0, "密码需包含至少 1 个大写字母"))
    r = post("/user/register", {"phone": phone_d, "password": "ABC@1234"})
    check("用户注册-缺少小写字母", (r.get("code"), r.get("msg")), (0, "密码需包含至少 1 个小写字母"))
    r = post("/user/register", {"phone": phone_d, "password": "Abcd1234"})
    check("用户注册-缺少特殊字符", (r.get("code"), r.get("msg")), (0, "密码需包含至少 1 个特殊字符（如 @ # $ ! %）"))

    # 8. 用户密码登录
    r = post("/user/login", {"phone": phone, "password": "User@1234"})
    check("用户密码登录成功", (r.get("code"), r.get("data", {}).get("name")), (200, "小明"))
    r = post("/user/login", {"phone": phone, "password": "badpwd"})
    check("用户密码登录-密码错误", r.get("code"), 4001)
    check_contains("用户密码错误提示", r.get("msg"), "密码错误")
    r = post("/user/login", {"phone": phone_unregistered, "password": "User@1234"})
    check("用户密码登录-未注册", r.get("code"), 4001)
    check_contains("未注册提示", r.get("msg"), "该手机号还未注册")

    r = get("/user/current")
    check("用户登录后访问 /user/current", (r.get("code"), r.get("data", {}).get("phone")), (1, phone))

    # 9. 随机验证码登录（6 位，5 分钟有效）
    new_phone = phone_c
    r = post("/user/sendMsg", {"phone": new_phone})
    check("发送验证码", r.get("code"), 1)
    m = re.search(r"验证码：(\d{6})", r.get("data", "") or "")
    if not m:
        print("[FAIL] 未能在返回值中解析 6 位验证码")
        failed += 1
        return
    code = m.group(1)
    wrong_code = "000000" if code != "000000" else "111111"
    r = post("/user/login", {"phone": new_phone, "code": wrong_code})
    check("验证码登录-验证码错误", r.get("code"), 4001)
    check_contains("验证码错误提示", r.get("msg"), "验证码错误")

    r = post("/user/login", {"phone": new_phone, "code": code})
    check("验证码登录-新手机号自动注册并登录", r.get("code"), 200)
    check("自动注册生成昵称", r.get("data", {}).get("name"), "用户" + new_phone[-4:])

    r = post("/user/logout", {})
    check("用户退出", r.get("code"), 1)
    r = get("/user/current")
    check("退出后访问 /user/current 被拦截", r.get("msg"), "NOTLOGIN")

    # 10. 5 分钟内失败 5 次锁定
    r = post("/employee/register", {
        "username": lock_user, "name": "锁定测试", "phone": phone_unregistered, "password": "Lock@1234"
    })
    check("锁定测试账号注册", r.get("code"), 1)

    last_msg = ""
    for i in range(1, 6):
        r = post("/employee/login", {"username": lock_user, "password": "Wrong@1234"})
        last_msg = r.get("msg") or ""
        if i < 5:
            check(f"第 {i} 次失败仍可重试", r.get("code"), 4001)
    check("第 5 次失败触发锁定", "锁定" in last_msg, True)
    check_contains("第 5 次失败提示倒计时", last_msg, "分钟后重试")

    r = post("/employee/login", {"username": lock_user, "password": "Lock@1234"})
    check("锁定期间正确密码也无法登录", r.get("code"), 4003)
    check_contains("锁定期间提示", r.get("msg"), "账号已锁定")

    print(f"\n合计：通过 {passed} 项，失败 {failed} 项")
    sys.exit(0 if failed == 0 else 1)


if __name__ == "__main__":
    try:
        main()
    except urllib.error.URLError as e:
        print("无法连接服务，请先启动项目：", e)
        sys.exit(2)
