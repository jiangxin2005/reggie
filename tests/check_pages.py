"""页面自检：检查关键文案与结构是否完整"""
import urllib.request

PAGES = ["/backend/page/login/login.html", "/front/page/login.html",
         "/backend/index.html", "/front/index.html"]

for path in PAGES:
    html = urllib.request.urlopen("http://localhost:8080" + path, timeout=10).read().decode("utf-8")
    print(f"{path:38s} 长度 {len(html):6d}  pwdError {html.count('pwdError'):2d}  "
          f"6位验证码 {html.count('6 位验证码')}  script {html.count('<script')}/{html.count('</script>')}  "
          f"花括号 {html.count('{')}/{html.count('}')}")
