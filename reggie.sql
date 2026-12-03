-- 瑞吉外卖 reggie 数据库初始化脚本（第10章 注册登录模块）
-- 使用方式：在 Navicat / IDEA Database / MySQL 命令行中执行本文件

CREATE DATABASE IF NOT EXISTS reggie DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE reggie;

-- ----------------------------
-- 员工表（管理端登录使用）
-- ----------------------------
CREATE TABLE IF NOT EXISTS employee (
    id          BIGINT       NOT NULL COMMENT '主键',
    name        VARCHAR(32)  NOT NULL COMMENT '姓名',
    username    VARCHAR(32)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(64)  NOT NULL COMMENT '登录密码（MD5 加密）',
    phone       VARCHAR(11)  NOT NULL COMMENT '手机号',
    sex         CHAR(2)      NOT NULL COMMENT '性别',
    id_number   VARCHAR(18)  DEFAULT NULL COMMENT '身份证号',
    avatar      VARCHAR(500) DEFAULT NULL COMMENT '头像',
    status      INT          NOT NULL DEFAULT 1 COMMENT '状态：1启用，0禁用',
    create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME     DEFAULT NULL COMMENT '更新时间',
    create_user BIGINT       DEFAULT NULL COMMENT '创建人',
    update_user BIGINT       DEFAULT NULL COMMENT '修改人',
    PRIMARY KEY (id),
    UNIQUE KEY uk_employee_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '员工信息';

-- ----------------------------
-- 用户表（用户端注册、登录使用）
-- ----------------------------
CREATE TABLE IF NOT EXISTS user (
    id          BIGINT       NOT NULL COMMENT '主键',
    name        VARCHAR(32)  DEFAULT NULL COMMENT '昵称',
    phone       VARCHAR(11)  NOT NULL COMMENT '手机号（登录账号）',
    password    VARCHAR(64)  DEFAULT NULL COMMENT '登录密码（MD5 加密，验证码登录自动注册时可为空）',
    sex         CHAR(2)      DEFAULT NULL COMMENT '性别',
    avatar      VARCHAR(500) DEFAULT NULL COMMENT '头像',
    status      INT          NOT NULL DEFAULT 1 COMMENT '状态：1启用，0禁用',
    create_time DATETIME     DEFAULT NULL COMMENT '创建时间',
    update_time DATETIME     DEFAULT NULL COMMENT '更新时间',
    create_user BIGINT       DEFAULT NULL COMMENT '创建人',
    update_user BIGINT       DEFAULT NULL COMMENT '修改人',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_phone (phone)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户信息';

-- ----------------------------
-- 初始管理员账号：admin / Admin@123456
-- 密码为 Admin@123456 的 MD5 值，符合“8 位以上、含大小写字母和特殊字符”的规则
-- ----------------------------
INSERT IGNORE INTO employee (id, name, username, password, phone, sex, status, create_time, update_time, create_user, update_user)
VALUES (1, '管理员', 'admin', '0f2797f2182804d0cc7f0b85d254c146', '13800138000', '男', 1, NOW(), NOW(), 1, 1);

-- 如果库里还留着旧的弱密码 123456，一并升级为新密码
UPDATE employee SET password = '0f2797f2182804d0cc7f0b85d254c146', update_time = NOW()
WHERE username = 'admin' AND password = 'e10adc3949ba59abbe56e057f20f883e';

SELECT '初始化完成' AS result, (SELECT COUNT(*) FROM employee) AS employee_count, (SELECT COUNT(*) FROM user) AS user_count;
