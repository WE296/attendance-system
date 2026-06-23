-- ============================================================
-- 企业员工考勤与请假系统 — MySQL 数据库表结构设计
-- 版本: V1.0 | 日期: 2026-06-16
-- 数据库名称: attendance_system
-- 字符集: utf8mb4 | 排序规则: utf8mb4_unicode_ci
-- 存储引擎: InnoDB（全部表）
-- ============================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS attendance_system
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE attendance_system;

-- ============================================================
-- 1. 部门表（departments）
-- 说明: 存储公司组织架构，用于用户归属和报表统计维度
-- ============================================================
CREATE TABLE departments (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '部门ID',
    name            VARCHAR(64)     NOT NULL                 COMMENT '部门名称',
    parent_id       INT UNSIGNED    DEFAULT NULL             COMMENT '上级部门ID（支持树形结构）',
    manager_id      INT UNSIGNED    DEFAULT NULL             COMMENT '部门负责人ID（关联users表）',
    sort_order      INT             DEFAULT 0                COMMENT '排序序号',
    is_deleted      TINYINT(1)      DEFAULT 0                COMMENT '软删除标记：0=正常，1=已删除',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_parent_id (parent_id),
    INDEX idx_is_deleted (is_deleted)
) ENGINE=InnoDB COMMENT='部门表';


-- ============================================================
-- 2. 角色表（roles）
-- 说明: 基于RBAC的角色定义，控制功能访问权限
-- ============================================================
CREATE TABLE roles (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '角色ID',
    name            VARCHAR(32)     NOT NULL                 COMMENT '角色名称（如：employee, manager, hr, admin）',
    display_name    VARCHAR(64)     NOT NULL                 COMMENT '角色显示名称（如：普通员工、部门经理）',
    description     VARCHAR(255)    DEFAULT NULL             COMMENT '角色描述',
    is_system       TINYINT(1)      DEFAULT 0                COMMENT '是否系统内置角色：0=否，1=是（不可删除）',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_name (name)
) ENGINE=InnoDB COMMENT='角色表';


-- ============================================================
-- 3. 用户表（users）
-- 说明: 系统核心用户表，覆盖员工和经理，通过role_id区分角色
--       经理也是普通用户的扩展（通过manager_id建立上下级汇报关系）
-- ============================================================
CREATE TABLE users (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '用户ID',
    username        VARCHAR(32)     NOT NULL                 COMMENT '登录用户名（唯一）',
    password_hash   VARCHAR(255)    NOT NULL                 COMMENT '密码哈希值（bcrypt）',
    real_name       VARCHAR(32)     NOT NULL                 COMMENT '真实姓名',
    email           VARCHAR(128)    DEFAULT NULL             COMMENT '邮箱地址',
    phone           VARCHAR(20)     DEFAULT NULL             COMMENT '手机号码',
    employee_no     VARCHAR(32)     DEFAULT NULL             COMMENT '工号（唯一）',
    department_id   INT UNSIGNED    DEFAULT NULL             COMMENT '所属部门ID',
    role_id         INT UNSIGNED    NOT NULL                 COMMENT '角色ID',
    manager_id      INT UNSIGNED    DEFAULT NULL             COMMENT '直属经理ID（自关联外键，指向users.id）',
    status          TINYINT(1)      DEFAULT 1                COMMENT '账号状态：1=在职，0=离职，2=冻结',
    gender          CHAR(1)         DEFAULT NULL             COMMENT '性别：M=男，F=女',
    hire_date       DATE            DEFAULT NULL             COMMENT '入职日期',
    leave_date      DATE            DEFAULT NULL             COMMENT '离职日期',
    last_login_at   DATETIME        DEFAULT NULL             COMMENT '最后登录时间',
    login_attempts  TINYINT         DEFAULT 0                COMMENT '连续登录失败次数',
    locked_until    DATETIME        DEFAULT NULL             COMMENT '账号锁定截止时间',
    password_changed_at DATETIME    DEFAULT NULL             COMMENT '最后修改密码时间',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted      TINYINT(1)      DEFAULT 0                COMMENT '软删除标记：0=正常，1=已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_employee_no (employee_no),
    INDEX idx_department (department_id),
    INDEX idx_role (role_id),
    INDEX idx_manager (manager_id),
    INDEX idx_status (status),
    INDEX idx_is_deleted (is_deleted),
    INDEX idx_email (email),
    CONSTRAINT fk_users_department FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_users_manager FOREIGN KEY (manager_id) REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB COMMENT='用户表（员工/经理/管理员/HR）';


-- 部门负责人外键（延迟添加，避免循环依赖）
ALTER TABLE departments
    ADD CONSTRAINT fk_departments_manager FOREIGN KEY (manager_id) REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE;


-- ============================================================
-- 4. 请假类型配置表（leave_types）
-- 说明: 由管理员配置各类请假类型及其年度额度规则
-- ============================================================
CREATE TABLE leave_types (
    id                  INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '请假类型ID',
    name                VARCHAR(32)     NOT NULL                 COMMENT '类型名称（如：年假、病假、事假、婚假）',
    default_days        DECIMAL(4,1)    NOT NULL DEFAULT 0.0     COMMENT '年度默认额度（天），支持半天=0.5',
    is_enabled          TINYINT(1)      DEFAULT 1                COMMENT '是否启用：0=禁用，1=启用',
    allow_overdraft     TINYINT(1)      DEFAULT 0                COMMENT '是否允许超额使用：0=否，1=是',
    require_attachment  TINYINT(1)      DEFAULT 0                COMMENT '是否需要上传附件：0=否，1=是',
    approval_level      TINYINT         DEFAULT 1                COMMENT '审批层级：1=一级审批，2=二级审批',
    sort_order          INT             DEFAULT 0                COMMENT '排序序号',
    description         VARCHAR(255)    DEFAULT NULL             COMMENT '类型说明',
    created_at          DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_name (name)
) ENGINE=InnoDB COMMENT='请假类型配置表';


-- ============================================================
-- 5. 请假额度表（leave_balances）
-- 说明: 按员工+年份+请假类型维度记录额度使用情况（额度账户模式）
-- ============================================================
CREATE TABLE leave_balances (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '额度ID',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '员工ID',
    leave_type_id   INT UNSIGNED    NOT NULL                 COMMENT '请假类型ID',
    year            SMALLINT        NOT NULL                 COMMENT '年份（如2026）',
    total_days      DECIMAL(4,1)    NOT NULL DEFAULT 0.0     COMMENT '年度总额度（天）',
    used_days       DECIMAL(4,1)    NOT NULL DEFAULT 0.0     COMMENT '已使用天数',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_type_year (user_id, leave_type_id, year),
    INDEX idx_user_year (user_id, year),
    INDEX idx_leave_type (leave_type_id),
    CONSTRAINT fk_balance_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_balance_type FOREIGN KEY (leave_type_id) REFERENCES leave_types(id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB COMMENT='请假额度表';


-- ============================================================
-- 6. 请假申请表（leave_requests）
-- 说明: 员工提交的请假申请，含日期冲突/额度校验约束
-- 单号格式: LV-YYYYMMDD-XXXX（如 LV-20260616-0001）
-- ============================================================
CREATE TABLE leave_requests (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '申请ID',
    request_no      VARCHAR(20)     NOT NULL                 COMMENT '申请单号（LV-年月日-流水号）',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '申请人ID',
    leave_type_id   INT UNSIGNED    NOT NULL                 COMMENT '请假类型ID',
    start_date      DATE            NOT NULL                 COMMENT '开始日期',
    end_date        DATE            NOT NULL                 COMMENT '结束日期',
    start_period    TINYINT         DEFAULT 1                COMMENT '开始时段：1=上午，2=下午',
    end_period      TINYINT         DEFAULT 2                COMMENT '结束时段：1=上午，2=下午',
    total_days      DECIMAL(4,1)    NOT NULL                 COMMENT '请假天数（系统计算）',
    reason          VARCHAR(500)    NOT NULL                 COMMENT '请假事由',
    attachment_url  VARCHAR(500)    DEFAULT NULL             COMMENT '附件URL（病假证明等）',
    status          ENUM('pending','approved','rejected','withdrawn') DEFAULT 'pending' COMMENT '审批状态',
    submitted_at    DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    withdrawn_at    DATETIME        DEFAULT NULL             COMMENT '撤回时间',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_request_no (request_no),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_date_range (start_date, end_date),
    INDEX idx_submitted (submitted_at),
    INDEX idx_leave_type (leave_type_id),
    CONSTRAINT fk_leave_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_leave_type FOREIGN KEY (leave_type_id) REFERENCES leave_types(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_leave_dates CHECK (end_date >= start_date),
    CONSTRAINT chk_leave_days CHECK (total_days > 0)
) ENGINE=InnoDB COMMENT='请假申请表';


-- ============================================================
-- 7. 出差申请表（business_trips）
-- 说明: 员工提交的出差申请，不计入请假额度
-- 单号格式: BT-YYYYMMDD-XXXX（如 BT-20260616-0001）
-- ============================================================
CREATE TABLE business_trips (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '申请ID',
    request_no      VARCHAR(20)     NOT NULL                 COMMENT '申请单号（BT-年月日-流水号）',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '申请人ID',
    destination     VARCHAR(128)    NOT NULL                 COMMENT '出差目的地',
    start_date      DATE            NOT NULL                 COMMENT '开始日期',
    end_date        DATE            NOT NULL                 COMMENT '结束日期',
    total_days      DECIMAL(4,1)    NOT NULL                 COMMENT '出差天数（系统计算）',
    reason          VARCHAR(500)    NOT NULL                 COMMENT '出差事由',
    estimated_cost  DECIMAL(10,2)   DEFAULT NULL             COMMENT '预计费用（元）',
    companions      VARCHAR(255)    DEFAULT NULL             COMMENT '同行人员（逗号分隔或姓名列表）',
    status          ENUM('pending','approved','rejected','withdrawn') DEFAULT 'pending' COMMENT '审批状态',
    submitted_at    DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    withdrawn_at    DATETIME        DEFAULT NULL             COMMENT '撤回时间',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_request_no (request_no),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_date_range (start_date, end_date),
    INDEX idx_submitted (submitted_at),
    CONSTRAINT fk_trip_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_trip_dates CHECK (end_date >= start_date),
    CONSTRAINT chk_trip_days CHECK (total_days > 0)
) ENGINE=InnoDB COMMENT='出差申请表';


-- ============================================================
-- 8. 审批记录表（approval_logs）
-- 说明: 记录每一次审批操作（通过/驳回），支持多级审批
--       通过 request_type 字段区分审批的是请假申请还是出差申请
-- ============================================================
CREATE TABLE approval_logs (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '审批记录ID',
    request_type    ENUM('leave','business_trip')            NOT NULL COMMENT '申请类型',
    request_id      INT UNSIGNED    NOT NULL                 COMMENT '申请ID（leave_requests.id 或 business_trips.id）',
    approver_id     INT UNSIGNED    NOT NULL                 COMMENT '审批人ID（经理）',
    approval_level  TINYINT         DEFAULT 1                COMMENT '审批层级序号（1=一级，2=二级）',
    action          ENUM('approved','rejected')              NOT NULL COMMENT '审批动作',
    comment         VARCHAR(300)    DEFAULT NULL             COMMENT '对外审批意见（发送给申请人）',
    internal_note   VARCHAR(300)    DEFAULT NULL             COMMENT '内部备注（仅审批方可见）',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '审批时间',
    PRIMARY KEY (id),
    INDEX idx_request (request_type, request_id),
    INDEX idx_approver (approver_id),
    INDEX idx_created (created_at),
    CONSTRAINT fk_approval_approver FOREIGN KEY (approver_id) REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB COMMENT='审批记录表';


-- ============================================================
-- 9. 节假日配置表（holidays）
-- 说明: 管理员配置的法定节假日及调休工作日，考勤判定依据
-- ============================================================
CREATE TABLE holidays (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '节假日ID',
    holiday_date    DATE            NOT NULL                 COMMENT '日期',
    holiday_type    ENUM('holiday','workday_swap')           NOT NULL COMMENT '类型：holiday=法定节假日，workday_swap=调休工作日',
    description     VARCHAR(128)    DEFAULT NULL             COMMENT '描述（如：春节、劳动节、国庆调休上班）',
    year            SMALLINT        NOT NULL                 COMMENT '所属年份',
    created_by      INT UNSIGNED    DEFAULT NULL             COMMENT '创建人ID',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_date (holiday_date),
    INDEX idx_year (year),
    INDEX idx_type (holiday_type),
    CONSTRAINT fk_holiday_creator FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB COMMENT='节假日配置表';


-- ============================================================
-- 10. 考勤记录表（attendance_records）
-- 说明: 每日考勤明细，由系统定时任务自动生成，结合请假/出差申请自动标记状态
--       这是核心业务表，数据量最大（员工数 × 工作日数）
-- ============================================================
CREATE TABLE attendance_records (
    id                  INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '考勤记录ID',
    user_id             INT UNSIGNED    NOT NULL                 COMMENT '员工ID',
    attendance_date     DATE            NOT NULL                 COMMENT '考勤日期',
    check_in_time       TIME            DEFAULT NULL             COMMENT '上班打卡时间',
    check_out_time      TIME            DEFAULT NULL             COMMENT '下班打卡时间',
    work_hours          DECIMAL(4,2)    DEFAULT NULL             COMMENT '当日工时（小时）',
    status              ENUM('pending','present','late','early','late_early','leave','business_trip','absent','holiday')
                                        DEFAULT 'pending'        COMMENT '考勤状态',
    related_type        ENUM('leave_request','business_trip',NULL) DEFAULT NULL COMMENT '关联申请类型',
    related_request_id  INT UNSIGNED    DEFAULT NULL             COMMENT '关联请假/出差申请ID',
    is_anomaly          TINYINT(1)      DEFAULT 0                COMMENT '是否异常：0=正常，1=异常',
    anomaly_reason      VARCHAR(255)    DEFAULT NULL             COMMENT '异常原因描述',
    created_at          DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_date (user_id, attendance_date),
    INDEX idx_date (attendance_date),
    INDEX idx_status (status),
    INDEX idx_user_status (user_id, status),
    INDEX idx_is_anomaly (is_anomaly),
    CONSTRAINT fk_attendance_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB COMMENT='考勤记录表';


-- ============================================================
-- 11. 考勤统计表（attendance_stats）
-- 说明: 预计算的月度/年度考勤汇总数据，由定时任务生成，
--       避免每次查询都实时聚合海量考勤记录
-- ============================================================
CREATE TABLE attendance_stats (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '统计ID',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '员工ID',
    department_id   INT UNSIGNED    DEFAULT NULL             COMMENT '冗余部门ID（便于按部门统计）',
    period_type     ENUM('monthly','yearly')                 NOT NULL COMMENT '统计周期类型',
    period_value    VARCHAR(7)      NOT NULL                 COMMENT '周期值（月度=YYYY-MM，年度=YYYY）',
    should_attend   DECIMAL(4,1)    DEFAULT 0.0              COMMENT '应出勤天数',
    actual_attend   DECIMAL(4,1)    DEFAULT 0.0              COMMENT '实际出勤天数',
    late_count      INT             DEFAULT 0                COMMENT '迟到次数',
    early_count     INT             DEFAULT 0                COMMENT '早退次数',
    absent_count    INT             DEFAULT 0                COMMENT '缺勤天数',
    leave_details   JSON            DEFAULT NULL             COMMENT '请假明细（JSON: [{"type":"年假","days":2},{"type":"病假","days":1}])',
    trip_days       DECIMAL(4,1)    DEFAULT 0.0              COMMENT '出差天数',
    attendance_rate DECIMAL(5,2)    DEFAULT NULL             COMMENT '出勤率（百分比，如 96.50）',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_period (user_id, period_type, period_value),
    INDEX idx_period (period_type, period_value),
    INDEX idx_department_period (department_id, period_type, period_value),
    INDEX idx_attendance_rate (attendance_rate),
    CONSTRAINT fk_stats_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_stats_department FOREIGN KEY (department_id) REFERENCES departments(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB COMMENT='考勤统计表（月度/年度预计算）';


-- ============================================================
-- 12. 考勤异常表（attendance_anomalies）
-- 说明: 系统自动识别的考勤异常记录，供HR查看和处理
-- ============================================================
CREATE TABLE attendance_anomalies (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '异常ID',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '员工ID',
    anomaly_type    ENUM('absent_consecutive','late_frequent','pending_miss','absent_suspect') NOT NULL COMMENT '异常类型',
    anomaly_level   ENUM('minor','normal','severe')         DEFAULT 'normal' COMMENT '异常等级',
    start_date      DATE            NOT NULL                 COMMENT '异常开始日期',
    end_date        DATE            DEFAULT NULL             COMMENT '异常结束日期',
    description     VARCHAR(500)    DEFAULT NULL             COMMENT '异常描述',
    status          ENUM('pending','confirmed','ignored')    DEFAULT 'pending' COMMENT '处理状态',
    handled_by      INT UNSIGNED    DEFAULT NULL             COMMENT '处理人ID（HR/管理员）',
    handled_at      DATETIME        DEFAULT NULL             COMMENT '处理时间',
    handle_comment  VARCHAR(300)    DEFAULT NULL             COMMENT '处理意见',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_type_status (anomaly_type, status),
    INDEX idx_date_range (start_date, end_date),
    INDEX idx_handler (handled_by),
    CONSTRAINT fk_anomaly_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_anomaly_handler FOREIGN KEY (handled_by) REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB COMMENT='考勤异常表';


-- ============================================================
-- 13. 通知消息表（notifications）
-- 说明: 站内消息通知，含审批提醒、异常告警等
-- ============================================================
CREATE TABLE notifications (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '通知ID',
    user_id         INT UNSIGNED    NOT NULL                 COMMENT '接收人ID',
    type            ENUM('approval_request','approval_result','anomaly_alert','system_notice') NOT NULL COMMENT '通知类型',
    title           VARCHAR(128)    NOT NULL                 COMMENT '通知标题',
    content         VARCHAR(500)    NOT NULL                 COMMENT '通知内容',
    related_type    VARCHAR(32)     DEFAULT NULL             COMMENT '关联业务类型',
    related_id      INT UNSIGNED    DEFAULT NULL             COMMENT '关联业务ID',
    is_read         TINYINT(1)      DEFAULT 0                COMMENT '是否已读：0=未读，1=已读',
    read_at         DATETIME        DEFAULT NULL             COMMENT '阅读时间',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    INDEX idx_user_read (user_id, is_read),
    INDEX idx_created (created_at),
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB COMMENT='通知消息表';


-- ============================================================
-- 14. 审计日志表（audit_logs）
-- 说明: 记录关键操作的审计信息，满足安全合规需求
-- ============================================================
CREATE TABLE audit_logs (
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT  COMMENT '日志ID',
    user_id         INT UNSIGNED    DEFAULT NULL             COMMENT '操作人ID（NULL=系统操作）',
    username        VARCHAR(32)     DEFAULT NULL             COMMENT '操作人用户名（冗余便于查询）',
    action          VARCHAR(64)     NOT NULL                 COMMENT '操作类型（如：user.create, leave.approve, config.update）',
    target_type     VARCHAR(32)     DEFAULT NULL             COMMENT '操作目标类型（如：user, leave_request, leave_type）',
    target_id       INT UNSIGNED    DEFAULT NULL             COMMENT '操作目标ID',
    detail          JSON            DEFAULT NULL             COMMENT '操作详情（JSON格式）',
    ip_address      VARCHAR(45)     DEFAULT NULL             COMMENT '客户端IP地址',
    user_agent      VARCHAR(512)    DEFAULT NULL             COMMENT '客户端User-Agent',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_action (action),
    INDEX idx_created (created_at),
    INDEX idx_target (target_type, target_id),
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB COMMENT='审计日志表';


-- ============================================================
-- 15. 系统配置表（system_configs）
-- 说明: 存储系统级别的配置参数，支持热更新
-- ============================================================
CREATE TABLE system_configs (
    id              INT UNSIGNED    NOT NULL AUTO_INCREMENT  COMMENT '配置ID',
    config_key      VARCHAR(64)     NOT NULL                 COMMENT '配置键名',
    config_value    TEXT            NOT NULL                 COMMENT '配置值',
    config_type     VARCHAR(16)     DEFAULT 'string'         COMMENT '值类型：string, int, json, bool',
    description     VARCHAR(255)    DEFAULT NULL             COMMENT '配置说明',
    created_at      DATETIME        DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_config_key (config_key)
) ENGINE=InnoDB COMMENT='系统配置表';

-- 插入默认系统配置
INSERT INTO system_configs (config_key, config_value, config_type, description) VALUES
('work_start_time', '09:00', 'string', '默认上班时间'),
('work_end_time', '18:00', 'string', '默认下班时间'),
('login_max_attempts', '5', 'int', '登录失败锁定次数'),
('login_lock_minutes', '30', 'int', '登录锁定时间（分钟）'),
('session_timeout_hours', '8', 'int', '会话超时时间（小时）');


-- ============================================================
-- 16. 初始化种子数据
-- ============================================================

-- 角色数据
INSERT INTO roles (name, display_name, is_system, description) VALUES
('admin', '系统管理员', 1, '拥有系统所有权限'),
('manager', '部门经理', 1, '管理部门成员，审批申请'),
('employee', '普通员工', 1, '提交申请，查看个人考勤'),
('hr', 'HR专员', 1, '查看全公司考勤报表，处理考勤异常');

-- 请假类型数据
INSERT INTO leave_types (name, default_days, is_enabled, allow_overdraft, require_attachment, approval_level, sort_order, description) VALUES
('年假', 5.0, 1, 0, 0, 1, 1, '法定带薪年假'),
('病假', 3.0, 1, 1, 1, 1, 2, '需提供医院证明'),
('事假', 3.0, 1, 0, 0, 1, 3, '无薪事假'),
('婚假', 3.0, 1, 0, 0, 1, 4, '结婚假期'),
('产假', 98.0, 1, 0, 0, 2, 5, '法定产假'),
('丧假', 3.0, 1, 0, 0, 1, 6, '直系亲属丧事假期'),
('调休', 0.0, 1, 0, 0, 1, 7, '加班调休，额度由加班时长转换');


-- ============================================================
-- E-R 关系文字描述
-- ============================================================

/*
E-R 关系总览
============

┌─────────────────┐       ┌─────────────────┐       ┌──────────────────┐
│   departments   │       │      roles      │       │   leave_types    │
│─────────────────│       │─────────────────│       │──────────────────│
│ id (PK)         │       │ id (PK)         │       │ id (PK)          │
│ name            │       │ name (UK)       │       │ name (UK)        │
│ parent_id (FK→  │       │ display_name    │       │ default_days     │
│   departments)  │       │ is_system       │       │ is_enabled       │
│ manager_id (FK→ │       └────────┬────────┘       │ approval_level   │
│   users)        │                │                └────────┬─────────┘
└───────┬─────────┘                │                         │
        │                          │                         │
        │ 1:N                      │ 1:N                     │ 1:N
        ↓                          ↓                         ↓
┌─────────────────────────────────────────────────────────────────────────┐
│                              users                                       │
│ ──────────────────────────────────────────────────────────────────────── │
│ id (PK)  │ username (UK) │ employee_no (UK) │ real_name │ email          │
│ password_hash │ department_id (FK→departments) │ role_id (FK→roles)      │
│ manager_id (FK→users·自引用) │ status │ hire_date │ login_attempts        │
└────────────┬────────────────────────────────────────────────────────────┘
             │
             │ 1:N (申请人)                 │ 1:N (审批人)
             ↓                              ↓
  ┌──────────────────────┐    ┌──────────────────────────────┐
  │   leave_requests     │    │      approval_logs           │
  │──────────────────────│    │──────────────────────────────│
  │ id (PK)              │    │ id (PK)                      │
  │ request_no (UK)      │    │ request_type (leave/         │
  │ user_id (FK→users)   │◄───│   business_trip)             │
  │ leave_type_id        │    │ request_id (FK→对应申请表)     │
  │   (FK→leave_types)   │    │ approver_id (FK→users)       │
  │ start_date/end_date  │    │ approval_level               │
  │ total_days           │    │ action (approved/rejected)   │
  │ status               │    │ comment / internal_note      │
  │ reason/attachment    │    └──────────────────────────────┘
  └──────────────────────┘
             │
             │ 1:N (申请人)
             ↓
  ┌──────────────────────┐
  │   business_trips     │
  │──────────────────────│
  │ id (PK)              │
  │ request_no (UK)      │
  │ user_id (FK→users)   │
  │ destination          │
  │ start_date/end_date  │
  │ total_days           │
  │ status / reason      │
  └──────────────────────┘

        ┌──────────────────────────────┐
        │     attendance_records       │
        │──────────────────────────────│
        │ id (PK)                      │
        │ user_id (FK→users) (UK合)    │  ← 联合唯一(user_id, attendance_date)
        │ attendance_date (UK合)       │
        │ check_in_time / check_out_time│
        │ status                       │
        │ related_type / related_id    │  → 关联 leave_requests 或 business_trips
        │ is_anomaly                   │
        └──────────────┬───────────────┘
                       │
                       │ 预计算汇总
                       ↓
        ┌──────────────────────────────┐
        │     attendance_stats         │
        │──────────────────────────────│
        │ id (PK)                      │
        │ user_id (FK→users)           │
        │ department_id (FK→departments)│
        │ period_type / period_value   │
        │ should_attend / actual_attend│
        │ late_count / early_count     │
        │ absent_count / leave_details │
        │ attendance_rate              │
        └──────────────────────────────┘

        ┌──────────────────────────────┐
        │   attendance_anomalies       │
        │──────────────────────────────│
        │ id (PK)                      │
        │ user_id (FK→users)           │
        │ anomaly_type / anomaly_level │
        │ start_date / end_date        │
        │ status / handled_by          │
        └──────────────────────────────┘

        ┌──────────────┐  ┌──────────────┐  ┌──────────────┐
        │ leave_balances│  │  holidays    │  │ notifications │
        │──────────────│  │──────────────│  │──────────────│
        │ id (PK)      │  │ id (PK)      │  │ id (PK)      │
        │ user_id (FK) │  │ holiday_date │  │ user_id (FK) │
        │ leave_type_id│  │ holiday_type │  │ type/title   │
        │ year         │  │ description  │  │ content      │
        │ total_days   │  │ year         │  │ is_read      │
        │ used_days    │  └──────────────┘  └──────────────┘
        └──────────────┘


核心实体关系一览
────────────────

  departments ──< users ──< leave_requests ──< approval_logs
       │            │ 1:N          │ 1:N              │
       │ 1:N        │              │                  │
       │            │ 1:N          │                  │
       │            ├──< business_trips ──────────────┘
       │            │
       │            │ 1:N
       │            ├──< attendance_records
       │            │         │
       │            │         │ 预计算
       │            │         ↓
       │            ├──< attendance_stats
       │            │
       │            │ 1:N
       │            ├──< attendance_anomalies
       │            │
       │            │ 1:N
       │            ├──< leave_balances ──< leave_types
       │            │
       │            │ 1:N
       │            └──< notifications
       │
       │ 1:N
       └──< users (manager_id·自引用)

  roles ──< users
  holidays (独立配置表)


关系说明（按业务域）
────────────────────

【用户与组织】
  · departments.id  ←  users.department_id          (1个部门下有N个用户)
  · departments.manager_id ← users.id               (部门负责人)
  · users.id ← users.manager_id                     (员工→直属经理，自引用)

【权限与角色】
  · roles.id ← users.role_id                        (1个角色下有N个用户)

【请假申请】
  · users.id ← leave_requests.user_id               (1个用户有N条请假申请)
  · leave_types.id ← leave_requests.leave_type_id   (1种请假类型有N条申请)

【出差申请】
  · users.id ← business_trips.user_id               (1个用户有N条出差申请)

【审批记录】
  · leave_requests.id ← approval_logs.request_id    (审批请假，request_type='leave')
  · business_trips.id ← approval_logs.request_id    (审批出差，request_type='business_trip')
  · users.id ← approval_logs.approver_id            (1个经理有N条审批记录)

【考勤记录】
  · users.id ← attendance_records.user_id           (1个用户有N条考勤记录)
  · leave_requests.id / business_trips.id           (考勤关联申请来源)

【考勤统计】（预计算表）
  · users.id ← attendance_stats.user_id             (1个用户有N条统计记录)
  · departments.id ← attendance_stats.department_id (冗余字段，便于按部门查询)

【请假额度】
  · users.id ← leave_balances.user_id               (1个用户有N条额度记录)
  · leave_types.id ← leave_balances.leave_type_id   (1种类型有N条额度记录)
  · 联合唯一约束: (user_id, leave_type_id, year)

【考勤异常】
  · users.id ← attendance_anomalies.user_id         (1个用户有N条异常记录)

【节假日】
  · 独立配置表，与考勤记录逻辑关联（考勤生成时判断holiday_date）

【通知】
  · users.id ← notifications.user_id                (1个用户有N条通知)


表设计要点
──────────
1. 软删除：users、departments 使用 is_deleted 字段，避免误删导致级联数据丢失
2. 预计算：attendance_stats 表以空间换时间，避免月报/年报查询时实时聚合海量 attendance_records
3. 多态关联：approval_logs 通过 request_type + request_id 同时支持请假和出差两种审批
4. 审计追踪：audit_logs 独立记录所有关键操作，不受业务表变更影响
5. 配置外部化：system_configs 支持运行时修改核心参数（上班时间、锁定策略等）
6. 索引策略：核心查询路径（用户+日期、申请状态、审批人）均建立联合索引
*/

-- ============================================================
-- 17. 常用查询视图（可选）
-- ============================================================

-- 视图：员工待审批申请（经理视角）
CREATE OR REPLACE VIEW v_pending_requests AS
SELECT
    lr.id               AS request_id,
    'leave'             AS request_type,
    lr.request_no       AS request_no,
    lr.user_id          AS applicant_id,
    u.real_name         AS applicant_name,
    u.department_id     AS department_id,
    d.name              AS department_name,
    u.manager_id        AS manager_id,
    lt.name             AS leave_type_name,
    lr.start_date,
    lr.end_date,
    lr.total_days,
    lr.reason,
    lr.status,
    lr.submitted_at
FROM leave_requests lr
JOIN users u       ON lr.user_id = u.id
LEFT JOIN departments d ON u.department_id = d.id
LEFT JOIN leave_types lt ON lr.leave_type_id = lt.id
WHERE lr.status = 'pending'
  AND u.is_deleted = 0

UNION ALL

SELECT
    bt.id               AS request_id,
    'business_trip'     AS request_type,
    bt.request_no       AS request_no,
    bt.user_id          AS applicant_id,
    u.real_name         AS applicant_name,
    u.department_id     AS department_id,
    d.name              AS department_name,
    u.manager_id        AS manager_id,
    NULL                AS leave_type_name,
    bt.start_date,
    bt.end_date,
    bt.total_days,
    bt.reason,
    bt.status,
    bt.submitted_at
FROM business_trips bt
JOIN users u       ON bt.user_id = u.id
LEFT JOIN departments d ON u.department_id = d.id
WHERE bt.status = 'pending'
  AND u.is_deleted = 0

ORDER BY submitted_at ASC;


-- 视图：员工考勤月度概览
CREATE OR REPLACE VIEW v_attendance_monthly AS
SELECT
    u.id                AS user_id,
    u.real_name         AS real_name,
    u.department_id     AS department_id,
    d.name              AS department_name,
    DATE_FORMAT(ar.attendance_date, '%Y-%m') AS month,
    COUNT(*)            AS total_days,
    SUM(CASE WHEN ar.status = 'present' THEN 1 ELSE 0 END)  AS present_days,
    SUM(CASE WHEN ar.status = 'late' THEN 1 ELSE 0 END)     AS late_days,
    SUM(CASE WHEN ar.status = 'early' THEN 1 ELSE 0 END)    AS early_days,
    SUM(CASE WHEN ar.status = 'leave' THEN 1 ELSE 0 END)    AS leave_days,
    SUM(CASE WHEN ar.status = 'business_trip' THEN 1 ELSE 0 END) AS trip_days,
    SUM(CASE WHEN ar.status = 'absent' THEN 1 ELSE 0 END)   AS absent_days
FROM attendance_records ar
JOIN users u          ON ar.user_id = u.id
LEFT JOIN departments d ON u.department_id = d.id
WHERE u.is_deleted = 0
GROUP BY u.id, u.real_name, u.department_id, d.name, DATE_FORMAT(ar.attendance_date, '%Y-%m');
