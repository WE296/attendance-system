-- ============================================================
-- 企业员工考勤与请假系统 — 完整数据库 DDL
-- 版本: V1.0 | 基于 数据库表结构设计.sql
-- 共 15 张核心表
-- ============================================================

-- 1. 部门表
CREATE TABLE IF NOT EXISTS departments (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '部门ID',
    name            VARCHAR(64)     NOT NULL                 COMMENT '部门名称',
    parent_id       INT UNSIGNED    DEFAULT NULL             COMMENT '上级部门ID',
    manager_id      INT UNSIGNED    DEFAULT NULL             COMMENT '部门负责人ID',
    sort_order      INT             DEFAULT 0                COMMENT '排序序号',
    is_deleted      TINYINT(1)      DEFAULT 0                COMMENT '软删除标记',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_parent_id (parent_id),
    INDEX idx_is_deleted (is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';

-- 2. 角色表
CREATE TABLE IF NOT EXISTS roles (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '角色ID',
    name            VARCHAR(32)     NOT NULL                 COMMENT '角色名称',
    display_name    VARCHAR(64)     NOT NULL                 COMMENT '角色显示名称',
    description     VARCHAR(255)    DEFAULT NULL             COMMENT '角色描述',
    is_system       TINYINT(1)      DEFAULT 0                COMMENT '是否系统内置角色',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 3. 用户表
CREATE TABLE IF NOT EXISTS users (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '用户ID',
    username        VARCHAR(32)     NOT NULL                 COMMENT '登录用户名',
    password_hash   VARCHAR(255)    NOT NULL                 COMMENT '密码哈希(bcrypt)',
    real_name       VARCHAR(32)     NOT NULL                 COMMENT '真实姓名',
    email           VARCHAR(128)    DEFAULT NULL             COMMENT '邮箱',
    phone           VARCHAR(20)     DEFAULT NULL             COMMENT '手机号码',
    employee_no     VARCHAR(32)     DEFAULT NULL             COMMENT '工号',
    department_id   INT UNSIGNED    DEFAULT NULL             COMMENT '所属部门ID',
    role_id         INT UNSIGNED    NOT NULL                 COMMENT '角色ID',
    manager_id      INT UNSIGNED    DEFAULT NULL             COMMENT '直属经理ID',
    status          TINYINT(1)      DEFAULT 1                COMMENT '账号状态: 1=在职 0=离职 2=冻结',
    gender          CHAR(1)         DEFAULT NULL             COMMENT '性别: M/F',
    hire_date       DATE            DEFAULT NULL             COMMENT '入职日期',
    leave_date      DATE            DEFAULT NULL             COMMENT '离职日期',
    last_login_at   DATETIME        DEFAULT NULL             COMMENT '最后登录时间',
    login_attempts  TINYINT         DEFAULT 0                COMMENT '连续登录失败次数',
    locked_until    DATETIME        DEFAULT NULL             COMMENT '账号锁定截止时间',
    password_changed_at DATETIME    DEFAULT NULL             COMMENT '最后修改密码时间',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_deleted      TINYINT(1)      DEFAULT 0                COMMENT '软删除标记',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_employee_no (employee_no),
    INDEX idx_department (department_id),
    INDEX idx_role (role_id),
    INDEX idx_manager (manager_id),
    INDEX idx_status (status),
    INDEX idx_is_deleted (is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 4. 请假类型配置表
CREATE TABLE IF NOT EXISTS leave_types (
    id                  INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '请假类型ID',
    name                VARCHAR(32)     NOT NULL                 COMMENT '类型名称',
    default_days        DECIMAL(4,1)    NOT NULL DEFAULT 0.0     COMMENT '年度默认额度',
    is_enabled          TINYINT(1)      DEFAULT 1                COMMENT '是否启用',
    allow_overdraft     TINYINT(1)      DEFAULT 0                COMMENT '是否允许超额',
    require_attachment  TINYINT(1)      DEFAULT 0                COMMENT '是否需要附件',
    approval_level      TINYINT         DEFAULT 1                COMMENT '审批层级: 1/2',
    sort_order          INT             DEFAULT 0                COMMENT '排序序号',
    description         VARCHAR(255)    DEFAULT NULL             COMMENT '类型说明',
    created_at          DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='请假类型配置表';

-- 5. 请假额度表
CREATE TABLE IF NOT EXISTS leave_balances (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '额度ID',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '员工ID',
    leave_type_id   INT UNSIGNED    NOT NULL                 COMMENT '请假类型ID',
    year            SMALLINT        NOT NULL                 COMMENT '年份',
    total_days      DECIMAL(4,1)    NOT NULL DEFAULT 0.0     COMMENT '年度总额度',
    used_days       DECIMAL(4,1)    NOT NULL DEFAULT 0.0     COMMENT '已使用天数',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_type_year (user_id, leave_type_id, year),
    INDEX idx_user_year (user_id, year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='请假额度表';

-- 6. 请假申请表
CREATE TABLE IF NOT EXISTS leave_requests (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '申请ID',
    request_no      VARCHAR(20)     NOT NULL                 COMMENT '申请单号 LV-YYYYMMDD-XXXX',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '申请人ID',
    leave_type_id   INT UNSIGNED    NOT NULL                 COMMENT '请假类型ID',
    start_date      DATE            NOT NULL                 COMMENT '开始日期',
    end_date        DATE            NOT NULL                 COMMENT '结束日期',
    start_period    TINYINT         DEFAULT 1                COMMENT '开始时段: 1=上午 2=下午',
    end_period      TINYINT         DEFAULT 2                COMMENT '结束时段: 1=上午 2=下午',
    total_days      DECIMAL(4,1)    NOT NULL                 COMMENT '请假天数',
    reason          VARCHAR(500)    NOT NULL                 COMMENT '请假事由',
    attachment_url  VARCHAR(500)    DEFAULT NULL             COMMENT '附件URL',
    status          ENUM('pending','approved','rejected','withdrawn') DEFAULT 'pending',
    submitted_at    DATETIME        DEFAULT CURRENT_TIMESTAMP,
    withdrawn_at    DATETIME        DEFAULT NULL             COMMENT '撤回时间',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_request_no (request_no),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_date_range (start_date, end_date),
    INDEX idx_submitted (submitted_at),
    CONSTRAINT chk_leave_dates CHECK (end_date >= start_date),
    CONSTRAINT chk_leave_days CHECK (total_days > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='请假申请表';

-- 7. 出差申请表
CREATE TABLE IF NOT EXISTS business_trips (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '申请ID',
    request_no      VARCHAR(20)     NOT NULL                 COMMENT '申请单号 BT-YYYYMMDD-XXXX',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '申请人ID',
    destination     VARCHAR(128)    NOT NULL                 COMMENT '出差目的地',
    start_date      DATE            NOT NULL                 COMMENT '开始日期',
    end_date        DATE            NOT NULL                 COMMENT '结束日期',
    total_days      DECIMAL(4,1)    NOT NULL                 COMMENT '出差天数',
    reason          VARCHAR(500)    NOT NULL                 COMMENT '出差事由',
    estimated_cost  DECIMAL(10,2)   DEFAULT NULL             COMMENT '预计费用',
    companions      VARCHAR(255)    DEFAULT NULL             COMMENT '同行人员',
    status          ENUM('pending','approved','rejected','withdrawn') DEFAULT 'pending',
    submitted_at    DATETIME        DEFAULT CURRENT_TIMESTAMP,
    withdrawn_at    DATETIME        DEFAULT NULL,
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_request_no (request_no),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_date_range (start_date, end_date),
    CONSTRAINT chk_trip_dates CHECK (end_date >= start_date),
    CONSTRAINT chk_trip_days CHECK (total_days > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='出差申请表';

-- 8. 审批记录表
CREATE TABLE IF NOT EXISTS approval_logs (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '审批记录ID',
    request_type    ENUM('leave','business_trip')            NOT NULL COMMENT '申请类型',
    request_id      INT UNSIGNED    NOT NULL                 COMMENT '申请ID',
    approver_id     INT UNSIGNED    NOT NULL                 COMMENT '审批人ID',
    approval_level  TINYINT         DEFAULT 1                COMMENT '审批层级序号',
    action          ENUM('approved','rejected')              NOT NULL COMMENT '审批动作',
    comment         VARCHAR(300)    DEFAULT NULL             COMMENT '对外审批意见',
    internal_note   VARCHAR(300)    DEFAULT NULL             COMMENT '内部备注(仅审批方可见)',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '审批时间',
    PRIMARY KEY (id),
    INDEX idx_request (request_type, request_id),
    INDEX idx_approver (approver_id),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审批记录表';

-- 9. 节假日配置表
CREATE TABLE IF NOT EXISTS holidays (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '节假日ID',
    holiday_date    DATE            NOT NULL                 COMMENT '日期',
    holiday_type    ENUM('holiday','workday_swap')           NOT NULL COMMENT '类型',
    description     VARCHAR(128)    DEFAULT NULL             COMMENT '描述',
    year            SMALLINT        NOT NULL                 COMMENT '所属年份',
    created_by      INT UNSIGNED    DEFAULT NULL             COMMENT '创建人ID',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_date (holiday_date),
    INDEX idx_year (year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='节假日配置表';

-- 10. 考勤记录表
CREATE TABLE IF NOT EXISTS attendance_records (
    id                  INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '考勤记录ID',
    user_id             INT UNSIGNED    NOT NULL                 COMMENT '员工ID',
    attendance_date     DATE            NOT NULL                 COMMENT '考勤日期',
    check_in_time       TIME            DEFAULT NULL             COMMENT '上班打卡时间',
    check_out_time      TIME            DEFAULT NULL             COMMENT '下班打卡时间',
    work_hours          DECIMAL(4,2)    DEFAULT NULL             COMMENT '当日工时',
    status              ENUM('pending','present','late','early','late_early','leave','business_trip','absent','holiday')
                                        DEFAULT 'pending'        COMMENT '考勤状态',
    related_type        ENUM('leave_request','business_trip') DEFAULT NULL,
    related_request_id  INT UNSIGNED    DEFAULT NULL             COMMENT '关联申请ID',
    is_anomaly          TINYINT(1)      DEFAULT 0                COMMENT '是否异常',
    anomaly_reason      VARCHAR(255)    DEFAULT NULL             COMMENT '异常原因',
    created_at          DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_date (user_id, attendance_date),
    INDEX idx_date (attendance_date),
    INDEX idx_status (status),
    INDEX idx_user_status (user_id, status),
    INDEX idx_is_anomaly (is_anomaly)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤记录表';

-- 11. 考勤统计表
CREATE TABLE IF NOT EXISTS attendance_stats (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '统计ID',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '员工ID',
    department_id   INT UNSIGNED    DEFAULT NULL             COMMENT '冗余部门ID',
    period_type     ENUM('monthly','yearly')                 NOT NULL COMMENT '统计周期类型',
    period_value    VARCHAR(7)      NOT NULL                 COMMENT '周期值: YYYY-MM 或 YYYY',
    should_attend   DECIMAL(4,1)    DEFAULT 0.0              COMMENT '应出勤天数',
    actual_attend   DECIMAL(4,1)    DEFAULT 0.0              COMMENT '实际出勤天数',
    late_count      INT             DEFAULT 0                COMMENT '迟到次数',
    early_count     INT             DEFAULT 0                COMMENT '早退次数',
    absent_count    INT             DEFAULT 0                COMMENT '缺勤天数',
    leave_details   JSON            DEFAULT NULL             COMMENT '请假明细JSON',
    trip_days       DECIMAL(4,1)    DEFAULT 0.0              COMMENT '出差天数',
    attendance_rate DECIMAL(5,2)    DEFAULT NULL             COMMENT '出勤率(%)',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_period (user_id, period_type, period_value),
    INDEX idx_period (period_type, period_value),
    INDEX idx_department_period (department_id, period_type, period_value)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤统计表';

-- 12. 考勤异常表
CREATE TABLE IF NOT EXISTS attendance_anomalies (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '异常ID',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '员工ID',
    anomaly_type    ENUM('absent_consecutive','late_frequent','pending_miss','absent_suspect') NOT NULL,
    anomaly_level   ENUM('minor','normal','severe')         DEFAULT 'normal',
    start_date      DATE            NOT NULL                 COMMENT '异常开始日期',
    end_date        DATE            DEFAULT NULL             COMMENT '异常结束日期',
    description     VARCHAR(500)    DEFAULT NULL             COMMENT '异常描述',
    status          ENUM('pending','confirmed','ignored')    DEFAULT 'pending',
    handled_by      INT UNSIGNED    DEFAULT NULL             COMMENT '处理人ID',
    handled_at      DATETIME        DEFAULT NULL             COMMENT '处理时间',
    handle_comment  VARCHAR(300)    DEFAULT NULL             COMMENT '处理意见',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_type_status (anomaly_type, status),
    INDEX idx_date_range (start_date, end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤异常表';

-- 13. 通知消息表
CREATE TABLE IF NOT EXISTS notifications (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '通知ID',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '接收人ID',
    type            ENUM('approval_request','approval_result','anomaly_alert','system_notice') NOT NULL,
    title           VARCHAR(128)    NOT NULL                 COMMENT '通知标题',
    content         VARCHAR(500)    NOT NULL                 COMMENT '通知内容',
    related_type    VARCHAR(32)     DEFAULT NULL             COMMENT '关联业务类型',
    related_id      INT UNSIGNED    DEFAULT NULL             COMMENT '关联业务ID',
    is_read         TINYINT(1)      DEFAULT 0                COMMENT '是否已读',
    read_at         DATETIME        DEFAULT NULL             COMMENT '阅读时间',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_user_read (user_id, is_read),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知消息表';

-- 14. 审计日志表
CREATE TABLE IF NOT EXISTS audit_logs (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT  COMMENT '日志ID',
    user_id         INT UNSIGNED    DEFAULT NULL             COMMENT '操作人ID',
    username        VARCHAR(32)     DEFAULT NULL             COMMENT '操作人用户名',
    action          VARCHAR(64)     NOT NULL                 COMMENT '操作类型',
    target_type     VARCHAR(32)     DEFAULT NULL             COMMENT '操作目标类型',
    target_id       INT UNSIGNED    DEFAULT NULL             COMMENT '操作目标ID',
    detail          JSON            DEFAULT NULL             COMMENT '操作详情JSON',
    ip_address      VARCHAR(45)     DEFAULT NULL             COMMENT '客户端IP',
    user_agent      VARCHAR(512)    DEFAULT NULL             COMMENT '客户端UA',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_action (action),
    INDEX idx_created (created_at),
    INDEX idx_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审计日志表';

-- 15. 系统配置表
CREATE TABLE IF NOT EXISTS system_configs (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '配置ID',
    config_key      VARCHAR(64)     NOT NULL                 COMMENT '配置键名',
    config_value    TEXT            NOT NULL                 COMMENT '配置值',
    config_type     VARCHAR(16)     DEFAULT 'string'         COMMENT '值类型',
    description     VARCHAR(255)    DEFAULT NULL             COMMENT '配置说明',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- ============================================================
-- 种子数据
-- ============================================================
INSERT IGNORE INTO roles (name, display_name, is_system, description) VALUES
('admin', '系统管理员', 1, '拥有系统所有权限'),
('manager', '部门经理', 1, '管理部门成员，审批申请'),
('employee', '普通员工', 1, '提交申请，查看个人考勤'),
('hr', 'HR专员', 1, '查看全公司考勤报表，处理考勤异常');

INSERT IGNORE INTO leave_types (name, default_days, is_enabled, allow_overdraft, require_attachment, approval_level, sort_order, description) VALUES
('年假', 5.0, 1, 0, 0, 1, 1, '法定带薪年假'),
('病假', 3.0, 1, 1, 1, 1, 2, '需提供医院证明'),
('事假', 3.0, 1, 0, 0, 1, 3, '无薪事假'),
('婚假', 3.0, 1, 0, 0, 1, 4, '结婚假期'),
('产假', 98.0, 1, 0, 0, 2, 5, '法定产假'),
('丧假', 3.0, 1, 0, 0, 1, 6, '直系亲属丧事假期'),
('调休', 0.0, 1, 0, 0, 1, 7, '加班调休');

INSERT IGNORE INTO system_configs (config_key, config_value, config_type, description) VALUES
('work_start_time', '09:00', 'string', '默认上班时间'),
('work_end_time', '18:00', 'string', '默认下班时间'),
('login_max_attempts', '5', 'int', '登录失败锁定次数'),
('login_lock_minutes', '30', 'int', '登录锁定时间(分钟)'),
('session_timeout_hours', '8', 'int', '会话超时时间(小时)');

-- 插入默认管理员 (密码: admin123, bcrypt)
INSERT IGNORE INTO users (username, password_hash, real_name, role_id, status, employee_no) VALUES
('admin', '$2b$10$x9SXspFCa1jN6mxrOqPgu.b62rCz8xejD2B7ZGIP20jLXJBP68QIe', '系统管理员', 1, 1, 'ADMIN001');
