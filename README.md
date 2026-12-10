# 瑞吉外卖 · 注册登录系统（第 10 章）

按《Spring Boot 企业级开发教程（第 2 版）》第 10 章的瑞吉外卖项目，做了一个可以直接运行的注册登录版本。管理端能注册员工、登录、退出，用户端能注册顾客，并支持密码登录和验证码登录。未登录访问接口会被过滤器拦住。

## 本机实测情况

本项目已经在本机（Windows 11 + JDK 23 + MySQL 8.0.45）完整跑通：

- `mvn package` 编译打包成功，生成 `reggie-1.0.0.jar`；
- 应用启动约 4.6 秒，Tomcat 监听 8080 端口；
- `tests/api_test.py` 的 46 个断言全部通过，覆盖员工登录、员工注册、用户注册、密码强度校验、密码登录、随机验证码登录、5 分钟内失败 5 次锁定、退出和未登录拦截；
- 统一响应改造的三条必跑用例（`tests/result_check.py`）全部通过：正确账号返回 200、错误密码返回 4001、空用户名返回 400；
- 新增接口自测（`tests/employee_query_check.py`）8 项全部通过：未登录访问受保护接口返回 401、管理员登录后按 ID 查员工、用户登录后访问 /user/info；
- 管理端两个页面、用户端两个页面均返回 200。

想自己复验，先启动项目，再执行 `python tests/api_test.py`；只看登录三条用例就跑 `python tests/result_check.py`；看新增接口跑 `python tests/employee_query_check.py`。

## 一、技术栈

| 项目 | 选择 |
| --- | --- |
| 构建工具 | Maven |
| 框架 | Spring Boot 3.3.5 |
| 持久层 | MyBatis-Plus 3.5.7 |
| 数据库 | MySQL 8.0 |
| 密码加密 | MD5（Spring 自带 DigestUtils） |
| 密码规则 | 不少于 8 位，含大写字母、小写字母、特殊字符 |
| 登录防护 | 5 分钟内失败 5 次锁定 5 分钟（内存计数） |
| 登录状态 | HttpSession |
| 前端 | 原生 HTML + CSS + JavaScript（无 CDN，离线可用） |

说明：教材用的是 Spring Boot 2.x 和 `javax.servlet`。本项目改用 Spring Boot 3.3.5，Servlet 包名相应换成 `jakarta.servlet`，业务逻辑和包结构保持不变，这样在你本机的 JDK 23 上也能编译运行。

## 二、环境要求

- JDK 17 及以上（本机装的是 JDK 23，可以直接用）
- MySQL 8.0（本机已安装并运行，root 密码为 123456）
- IntelliJ IDEA（本机为 2026.1.1）
- 不需要单独安装 Maven，IDEA 自带

## 三、运行步骤

### 第 1 步：导入数据库

数据库已经在本机建好了，表结构和初始账号都在。如果换一台电脑，重新执行一次 `sql/reggie.sql` 即可。

用命令行执行：

```
mysql -uroot -p123456 --default-character-set=utf8mb4 < sql/reggie.sql
```

或者在 IDEA 里执行：右侧 Database 面板 → 连接本地 MySQL → 打开 `sql/reggie.sql` → 点击绿色三角运行。

执行完会有两张表：

- `employee`：员工表，管理端登录用
- `user`：用户表，用户端注册登录用

### 第 2 步：用 IDEA 打开项目

1. 打开 IDEA，选择 `File → Open`。
2. 选中 `reggie` 文件夹，点 OK。
3. 右下角出现 Maven 同步进度条，等它跑完。第一次要下载依赖，需要几分钟。

### 第 3 步：设置 JDK

1. `File → Project Structure → Project`。
2. SDK 选择 `23`（或你本机的 17/21）。
3. Language level 选 `17`。

项目的编译目标已经固定为 17，所以用 17 以上的 JDK 都不会有问题。

### 第 4 步：确认数据库账号密码

打开 `src/main/resources/application.yml`，检查这两行：

```yaml
username: root
password: 123456
```

如果本机 MySQL 密码不是 123456，改成你自己的。

### 第 5 步：启动

打开 `src/main/java/com/itheima/reggie/ReggieApplication.java`，点击类名左边的绿色三角，选择 Run。

控制台出现 `Started ReggieApplication` 就表示启动成功。

## 四、访问地址和测试账号

| 端 | 地址 | 账号 |
| --- | --- | --- |
| 管理端登录 | http://localhost:8080/backend/page/login/login.html | admin / 123456 |
| 管理端首页 | http://localhost:8080/backend/index.html | 登录后自动进入 |
| 用户端登录 | http://localhost:8080/front/page/login.html | 先注册，或用验证码登录 |
| 用户端首页 | http://localhost:8080/front/index.html | 登录后自动进入 |

用户端建议这样测：

1. 点「立即注册」，填手机号、密码，注册成功。
2. 回到密码登录，用手机号和密码登录。
3. 退出后，改用验证码登录。点「获取验证码」，页面上会直接显示 6 位验证码（演示环境没有接短信服务），5 分钟内有效，填进去就能登录。

## 五、接口一览

| 方法 | 路径 | 说明 | 需要登录 |
| --- | --- | --- | --- |
| POST | /employee/login | 员工登录 | 否 |
| POST | /employee/register | 员工注册 | 否 |
| POST | /employee/logout | 员工退出 | 否 |
| GET | /employee/current | 当前员工信息 | 是 |
| POST | /user/register | 用户注册 | 否 |
| POST | /user/login | 用户登录（密码或验证码） | 否 |
| POST | /user/sendMsg | 发送验证码 | 否 |
| POST | /user/logout | 用户退出 | 否 |
| GET | /user/current | 当前用户信息 | 是 |
| GET | /admin/employee/{id} | 按 ID 查询员工信息 | 是 |
| GET | /user/info | 当前用户信息（与 /user/current 同义） | 是 |

### 统一响应格式

登录接口已经改造成统一的 `Result` 响应，状态码取自 `ResultCode` 枚举：

```json
{ "code": 200, "msg": "操作成功", "data": {} }
```

| code | 含义 | 触发场景 |
| --- | --- | --- |
| 200 | 成功 | 账号密码 / 验证码校验通过 |
| 401 | 未登录或登录已过期 | 未登录访问受保护接口，由登录过滤器拦截 |
| 400 | 参数错误 | 用户名或手机号为空、格式不对、验证码缺失或过期 |
| 4001 | 账号或密码错误 | 账号不存在、密码或验证码不匹配、未注册 |
| 4002 | 账号已被禁用 | 账号状态为禁用 |
| 4003 | 账号已锁定 | 5 分钟内失败满 5 次，锁定 5 分钟 |
| 500 | 系统异常 | 兜底异常，由全局异常处理器返回 |

注册、退出、当前登录信息这几个接口暂时仍沿用旧的 `R` 结构：`code` 为 1 表示成功，0 表示失败。未登录访问受保护接口时，过滤器统一返回 `{"code":401,"msg":"NOTLOGIN","data":null}`，前端看到非成功码就跳登录页。

## 六、代码结构

```
reggie
├── pom.xml
├── api.http                             IDEA HTTP Client 接口测试脚本
├── sql/reggie.sql                       建库建表脚本
├── src/main/java/com/itheima/reggie
│   ├── ReggieApplication.java           启动类，扫描 @WebFilter
│   ├── common
│   │   ├── R.java                        旧版统一返回结果（注册/退出/current 仍在用）
│   │   ├── Result.java                   统一响应结果（登录接口使用）
│   │   ├── ResultCode.java               响应状态码枚举（200/401/400/4001/4002/4003/500）
│   │   ├── BaseContext.java              ThreadLocal 存当前登录 id
│   │   ├── Md5Util.java                  密码加密
│   │   ├── PasswordValidator.java        密码强度校验
│   │   ├── ValidateCodeUtils.java        随机验证码生成
│   │   ├── MyMetaObjectHandler.java      公共字段自动填充
│   │   ├── JacksonObjectMapper.java      Long 转字符串、日期格式化
│   │   ├── CustomException.java          业务异常
│   │   └── GlobalExceptionHandler.java  全局异常处理
│   ├── config
│   │   ├── MybatisPlusConfig.java        分页插件
│   │   └── WebMvcConfig.java             静态资源映射、消息转换器
│   ├── filter/LoginCheckFilter.java      登录拦截
│   ├── entity
│   │   ├── Employee.java
│   │   └── User.java
│   ├── mapper
│   │   ├── EmployeeMapper.java
│   │   └── UserMapper.java
│   ├── service
│   │   ├── EmployeeService.java
│   │   ├── UserService.java
│   │   ├── LoginAttemptService.java      登录失败计数与锁定
│   │   └── impl/                         两个实现类
│   └── controller
│       ├── EmployeeController.java
│       ├── AdminEmployeeController.java   按 ID 查询员工
│       └── UserController.java
└── src/main/resources
    ├── application.yml
    ├── backend
    │   ├── index.html                    管理端首页
    │   └── page/login/login.html         管理端登录、注册页
    └── front
        ├── index.html                    用户端首页
        └── page/login.html               用户端登录、注册页
└── tests
    ├── api_test.py                      完整接口自测（46 项断言）
    ├── result_check.py                  登录三条必跑用例（200/4001/400）
    └── employee_query_check.py          按 ID 查员工、/user/info 与 401 自测（8 项）
```

## 七、关键实现说明

### 1. 密码怎么处理

注册时把明文密码做 MD5，再存进数据库。登录时把用户输入的密码同样做 MD5，然后和库里的密文比对。这样数据库里看不到明文密码。

```java
employee.setPassword(Md5Util.encrypt(password));
```

初始管理员 admin 的密码在 SQL 里存的就是 `123456` 的 MD5 值。如果这个账号的密码被改过，用下面这条 SQL 恢复：

```sql
use reggie;
update employee set password = 'e10adc3949ba59abbe56e057f20f883e' where username = 'admin';
```

`e10adc3949ba59abbe56e057f20f883e` 就是 123456 的 MD5。

### 2. 登录状态怎么保存

登录成功后，把员工 id 或用户 id 放进 Session：

```java
request.getSession().setAttribute("employee", emp.getId());
```

Session 是服务端存的，浏览器只保存一个会话 id。关掉浏览器或点退出后，服务端的 Session 记录被清掉，再访问接口就要重新登录。

### 3. 未登录怎么拦住

`LoginCheckFilter` 拦截所有请求，先做两件事：

- 白名单里的登录、注册接口直接放行；
- 页面、js、css 这类静态资源直接放行。

剩下的接口检查 Session 里有没有 `employee` 或 `user`。两个都没有，就返回 `NOTLOGIN`，前端收到后跳登录页。

过滤器通过 `@WebFilter` 注册，启动类上的 `@ServletComponentScan` 负责扫描。

### 4. 公共字段怎么自动填

`create_time`、`update_time`、`create_user`、`update_user` 这几个字段不用每条 SQL 手动 set。实体类字段加 `@TableField(fill = ...)`，再写一个 `MyMetaObjectHandler` 统一赋值。

问题在于处理器里拿不到 Session。做法是在过滤器里把当前登录 id 放进 ThreadLocal（`BaseContext`），因为过滤器、Controller、Service 在同一个线程里执行，处理器就能取到。

### 5. 验证码怎么做的

`ValidateCodeUtils.generateCode(6)` 用 `SecureRandom` 生成 6 位数字，每次点击获取验证码都会重新生成，旧验证码同时失效。验证码以手机号为 key 存进 Session，另外记一个生成时间，超过 5 分钟就算过期。登录成功后立即删除，防止重复使用。

真实项目要接短信服务，这里为了让作业能演示，直接把验证码放在返回结果里，页面会显示出来。

### 6. 密码强度规则

注册时校验密码，规则写在 `PasswordValidator` 里：

- 长度 8 到 32 位；
- 至少 1 个大写字母；
- 至少 1 个小写字母；
- 至少 1 个特殊字符（非字母数字，例如 `@ # $ !`）；
- 只能是键盘上可见的 ASCII 字符，不允许中文和空格。

不满足时接口返回具体原因，例如「密码需包含至少 1 个特殊字符（如 @ # $ ! %）」。前端注册页也做了一遍同样的校验，两边规则保持一致。

注意：登录时只比对密码，不做强度校验。初始账号 admin 的密码仍是 123456，这是初始化数据，不受注册规则限制。

### 7. 登录失败锁定

`LoginAttemptService` 在内存里按账号记录失败：

- 员工按登录账号记，顾客按手机号记；
- 5 分钟内累计失败 5 次，锁定 5 分钟；
- 锁定期间即使密码或验证码正确也拒绝登录，提示里带剩余分钟数；
- 登录成功后清掉该账号的失败记录；
- 没到 5 次时，提示会告诉你还剩几次机会。

失败计数存在内存里（`ConcurrentHashMap`），重启应用就清空，适合单机演示。要持久化或多机共享，把 Map 换成 Redis 就行。

### 8. 统一响应怎么组织

课堂任务要求把登录接口改成统一响应版本，做了三件事：

1. 新建 `ResultCode` 枚举，把状态码和提示语集中管理（200 成功、400 参数错误、4001 账号或密码错误、4002 禁用、4003 锁定、500 系统异常）；
2. 新建 `Result` 响应类，提供 `success`、`error` 静态方法，Controller 直接返回 `Result<T>`；
3. `GlobalExceptionHandler` 捕获业务异常、唯一约束异常和兜底异常，统一封装成 `Result` 返回，不再把原始异常信息抛给前端。

登录接口按场景返回对应 code：账号或手机号为空返回 400，密码或验证码不匹配返回 4001，校验通过返回 200。前端登录页同时兼容 200 和旧的 1，避免改造后页面判断失效。

## 八、常见报错

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| `Access denied for user 'root'` | 密码不对 | 改 `application.yml` 里的 password |
| `Public Key Retrieval is not allowed` | 连接串少了参数 | 保留 url 里的 `allowPublicKeyRetrieval=true` |
| `Table 'reggie.employee' doesn't exist` | 没导库 | 重新执行 `sql/reggie.sql` |
| `Port 8080 was already in use` | 端口被占用 | 改 `server.port`，或关掉占用的程序 |
| Lombok 注解报红 | IDEA 没开注解处理 | `Settings → Build → Compiler → Annotation Processors` 勾选 Enable |
| 页面 404 | 静态资源映射没生效 | 确认 `WebMvcConfig` 里的 `/backend/**`、`/front/**` 映射存在 |
| 编译报 `Unsupported class file major version` | JDK 版本不匹配 | `Project Structure` 里把 SDK 调到 17 以上 |
| 提示「账号已锁定」 | 5 分钟内失败满 5 次 | 等 5 分钟，或者重启应用（失败计数在内存里） |
| 提示「密码错误」但密码没输错 | admin 密码被改过 | 执行第七节里重置 admin 密码的 SQL |

## 九、可以继续扩展的方向

- 员工管理：员工列表、启用禁用、编辑
- 分类、菜品、套餐、订单模块，按同样的 Mapper / Service / Controller 三层写
- 把 Session 换成 Redis + Token，做前后端分离
- 密码从 MD5 换成 BCrypt
- 验证码接真实短信平台，加发送频率限制
