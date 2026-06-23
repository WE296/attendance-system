# 请假申请模块 — RESTful API 文档（Swagger 风格）

**版本**：V1.0  
**Base URL**：`https://{host}:{port}/api`  
**认证方式**：`Authorization: Bearer <JWT>`  
**Content-Type**：`application/json`  
**日期**：2026-06-16

---

## 目录

- [1. 全局规范](#1-全局规范)
  - [1.1 通用响应结构](#11-通用响应结构)
  - [1.2 通用错误码](#12-通用错误码)
  - [1.3 认证说明](#13-认证说明)
- [2. 接口列表](#2-接口列表)
  - [POST /leaves — 提交请假申请](#post-leaves)
  - [GET /leaves — 查询我的申请列表](#get-leaves)
  - [GET /leaves/{id} — 查看申请详情](#get-leavesid)
  - [DELETE /leaves/{id} — 撤回申请](#delete-leavesid)
  - [GET /leaves/balance — 查询请假额度](#get-leavesbalance)
  - [GET /leaves/types — 查询可用的请假类型](#get-leavestypes)
  - [POST /leaves/upload — 上传请假附件](#post-leavesupload)
- [3. 审批接口](#3-审批接口)
  - [POST /approvals — 审批申请（通过/驳回）](#post-approvals)
  - [POST /approvals/batch — 批量审批](#post-approvalsbatch)
  - [GET /approvals/pending — 查询待审批列表](#get-approvalspending)

---

## 1. 全局规范

### 1.1 通用响应结构

```json
{
  "code": 200,
  "message": "success",
  "data": { },
  "timestamp": "2026-06-16T14:30:00"
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| `code` | int | 业务状态码，200=成功 |
| `message` | string | 提示信息 |
| `data` | object / array / null | 响应数据体 |
| `timestamp` | string | 响应时间戳（ISO 8601） |

**分页响应**：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [ ],
    "total": 42,
    "page": 1,
    "size": 10,
    "pages": 5
  },
  "timestamp": "2026-06-16T14:30:00"
}
```

### 1.2 通用错误码

| HTTP 状态码 | code | 说明 |
|-------------|------|------|
| 200 | 200 | 请求成功 |
| 400 | 400 | 请求参数校验失败 |
| 400 | 40001 | 请假额度不足 |
| 401 | 40100 | 未认证，Token 缺失或无效 |
| 401 | 40101 | Token 已过期 |
| 403 | 40300 | 无权限（非直属上下级不可审批） |
| 404 | 40400 | 申请记录不存在 |
| 409 | 40900 | 申请日期冲突 |
| 409 | 40901 | 申请已被处理，不可重复审批 |
| 500 | 50000 | 服务器内部错误 |

### 1.3 认证说明

所有接口均需在请求头携带 JWT Token：

```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

Token 有效期为 8 小时。过期后需重新登录。Token 中携带用户身份信息（userId、role），后端据此判定权限。

---

## 2. 接口列表

---

### POST /leaves

### 提交请假申请

> **权限**：普通员工（employee）、部门经理（manager）

#### 请求

```
POST /api/leaves
Content-Type: application/json
Authorization: Bearer <JWT>
```

#### 请求体 (JSON)

```json
{
  "leaveTypeId": 1,
  "startDate": "2026-06-19",
  "endDate": "2026-06-20",
  "startPeriod": 1,
  "endPeriod": 2,
  "reason": "个人事务处理",
  "attachmentUrl": "https://files.example.com/attachments/2026/06/e3a2b1.jpg"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `leaveTypeId` | Long | ✅ | 请假类型ID |
| `startDate` | String (date) | ✅ | 开始日期，格式 `YYYY-MM-DD`，≥ 今天 |
| `endDate` | String (date) | ✅ | 结束日期，格式 `YYYY-MM-DD`，≥ `startDate` |
| `startPeriod` | int | ❌ | 开始时段：`1`=上午，`2`=下午；默认 `1` |
| `endPeriod` | int | ❌ | 结束时段：`1`=上午，`2`=下午；默认 `2` |
| `reason` | String | ✅ | 请假事由，1～500 字 |
| `attachmentUrl` | String | ❌ | 附件 URL（需先通过 `/leaves/upload` 上传） |

> **校验规则**：
> - 日期范围不得与已有审批中/已通过申请重叠
> - 请假天数 = `startDate` 至 `endDate` 之间的工作日数（自动扣除周末 + 法定节假日）
> - 若 `startPeriod=2` 且 `endPeriod=1` 且为同一天 → 半天，计算为 0.5 天
> - 所选请假类型当前年度剩余额度必须 ≥ 申请天数

#### 成功响应 — `201 Created`

```json
{
  "code": 200,
  "message": "请假申请提交成功",
  "data": {
    "id": 1042,
    "requestNo": "LV-20260616-0042",
    "leaveTypeId": 1,
    "leaveTypeName": "年假",
    "startDate": "2026-06-19",
    "endDate": "2026-06-20",
    "startPeriod": 1,
    "endPeriod": 2,
    "totalDays": 2.0,
    "reason": "个人事务处理",
    "attachmentUrl": "https://files.example.com/attachments/2026/06/e3a2b1.jpg",
    "status": "pending",
    "statusLabel": "待审批",
    "submittedAt": "2026-06-16T14:30:00",
    "approver": {
      "id": 2001,
      "name": "王经理"
    }
  },
  "timestamp": "2026-06-16T14:30:00"
}
```

#### 失败响应示例

**① 额度不足** `400 Bad Request`

```json
{
  "code": 40001,
  "message": "请假额度不足：年假剩余 3.5 天，本次申请 4.0 天，请修改日期或选择其他请假类型",
  "data": {
    "leaveTypeId": 1,
    "leaveTypeName": "年假",
    "totalBalance": 5.0,
    "usedBalance": 1.5,
    "remainingBalance": 3.5,
    "requestDays": 4.0
  },
  "timestamp": "2026-06-16T14:30:05"
}
```

**② 日期冲突** `409 Conflict`

```json
{
  "code": 40900,
  "message": "所选日期范围内已有申请：2026-06-18 ~ 2026-06-20（单号 LV-20260615-0038），状态：审批中",
  "data": {
    "conflictRequestNo": "LV-20260615-0038",
    "conflictStartDate": "2026-06-18",
    "conflictEndDate": "2026-06-20",
    "conflictStatus": "pending"
  },
  "timestamp": "2026-06-16T14:30:05"
}
```

**③ 参数校验失败** `400 Bad Request`

```json
{
  "code": 400,
  "message": "参数校验失败",
  "data": {
    "errors": [
      { "field": "startDate", "message": "开始日期不能早于今天" },
      { "field": "reason", "message": "请假事由不能为空" }
    ]
  },
  "timestamp": "2026-06-16T14:30:05"
}
```

---

### GET /leaves

### 查询我的申请列表

> **权限**：普通员工（employee）、部门经理（manager）— 只返回本人提交的申请

#### 请求

```
GET /api/leaves?status=pending&leaveTypeId=1&startDate=2026-06-01&endDate=2026-06-30&page=1&size=10
Authorization: Bearer <JWT>
```

#### 查询参数

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `status` | String | ❌ | 状态筛选：`pending` / `approved` / `rejected` / `withdrawn`；不传=全部 |
| `leaveTypeId` | Long | ❌ | 请假类型ID筛选 |
| `startDate` | String (date) | ❌ | 提交时间范围开始（默认：30天前） |
| `endDate` | String (date) | ❌ | 提交时间范围结束（默认：今天） |
| `page` | int | ❌ | 页码，从 1 开始，默认 `1` |
| `size` | int | ❌ | 每页条数，默认 `10`，最大 `50` |
| `sort` | String | ❌ | 排序：`submittedAt,desc`（默认）/ `submittedAt,asc` |

#### 成功响应 — `200 OK`

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 1042,
        "requestNo": "LV-20260616-0042",
        "leaveTypeName": "年假",
        "startDate": "2026-06-19",
        "endDate": "2026-06-20",
        "totalDays": 2.0,
        "reason": "个人事务处理",
        "status": "pending",
        "statusLabel": "待审批",
        "approvalProgress": "0/1",
        "submittedAt": "2026-06-16T14:30:00"
      },
      {
        "id": 1038,
        "requestNo": "LV-20260615-0038",
        "leaveTypeName": "事假",
        "startDate": "2026-06-12",
        "endDate": "2026-06-12",
        "totalDays": 1.0,
        "reason": "办理证件",
        "status": "approved",
        "statusLabel": "已通过",
        "approvalProgress": "1/1",
        "submittedAt": "2026-06-10T09:15:00"
      }
    ],
    "total": 42,
    "page": 1,
    "size": 10,
    "pages": 5
  },
  "timestamp": "2026-06-16T14:35:00"
}
```

---

### GET /leaves/{id}

### 查看申请详情

> **权限**：申请人本人（employee/manager）或其直属经理（manager）

#### 请求

```
GET /api/leaves/1042
Authorization: Bearer <JWT>
```

#### 路径参数

| 参数 | 类型 | 说明 |
|------|------|------|
| `id` | Long | 申请ID |

#### 成功响应 — `200 OK`

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1042,
    "requestNo": "LV-20260616-0042",
    "applicant": {
      "id": 1001,
      "name": "张三",
      "employeeNo": "EMP-00101",
      "departmentName": "研发部"
    },
    "leaveTypeId": 1,
    "leaveTypeName": "年假",
    "startDate": "2026-06-19",
    "endDate": "2026-06-20",
    "startPeriod": 1,
    "endPeriod": 2,
    "totalDays": 2.0,
    "reason": "个人事务处理",
    "attachmentUrl": "https://files.example.com/attachments/2026/06/e3a2b1.jpg",
    "status": "approved",
    "statusLabel": "已通过",
    "balanceSnapshot": {
      "beforeApply": { "total": 5.0, "used": 1.5, "remaining": 3.5 },
      "afterApply": { "total": 5.0, "used": 3.5, "remaining": 1.5 }
    },
    "submittedAt": "2026-06-16T14:30:00",
    "approvalLogs": [
      {
        "id": 501,
        "approverName": "王经理",
        "action": "approved",
        "actionLabel": "通过",
        "comment": "同意",
        "createdAt": "2026-06-16T15:20:00"
      }
    ]
  },
  "timestamp": "2026-06-16T15:25:00"
}
```

---

### DELETE /leaves/{id}

### 撤回申请

> **权限**：申请人本人（employee）  
> **约束**：仅 `pending` 状态的申请可撤回

#### 请求

```
DELETE /api/leaves/1042
Authorization: Bearer <JWT>
```

#### 成功响应 — `200 OK`

```json
{
  "code": 200,
  "message": "申请已撤回，审批人将收到通知。您可以修改后重新提交。",
  "data": {
    "id": 1042,
    "requestNo": "LV-20260616-0042",
    "status": "withdrawn",
    "statusLabel": "已撤回",
    "withdrawnAt": "2026-06-16T16:00:00"
  },
  "timestamp": "2026-06-16T16:00:00"
}
```

#### 失败响应 — `400 Bad Request`

```json
{
  "code": 400,
  "message": "当前申请状态为「已通过」，不可撤回",
  "data": {
    "currentStatus": "approved"
  },
  "timestamp": "2026-06-16T16:00:05"
}
```

---

### GET /leaves/balance

### 查询请假额度

> **权限**：已登录用户（employee/manager）— 返回本人的额度

#### 请求

```
GET /api/leaves/balance?year=2026
Authorization: Bearer <JWT>
```

#### 查询参数

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `year` | int | ❌ | 年份，默认当前年份 |

#### 成功响应 — `200 OK`

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "leaveTypeId": 1,
      "leaveTypeName": "年假",
      "totalDays": 5.0,
      "usedDays": 1.5,
      "remainingDays": 3.5
    },
    {
      "leaveTypeId": 2,
      "leaveTypeName": "病假",
      "totalDays": 3.0,
      "usedDays": 0.0,
      "remainingDays": 3.0
    },
    {
      "leaveTypeId": 3,
      "leaveTypeName": "事假",
      "totalDays": 3.0,
      "usedDays": 1.0,
      "remainingDays": 2.0
    }
  ],
  "timestamp": "2026-06-16T14:30:00"
}
```

---

### GET /leaves/types

### 查询可用的请假类型

> **权限**：已登录用户（employee/manager）

#### 请求

```
GET /api/leaves/types
Authorization: Bearer <JWT>
```

#### 成功响应 — `200 OK`

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "leaveTypeId": 1,
      "name": "年假",
      "defaultDays": 5.0,
      "requireAttachment": false,
      "description": "法定带薪年假"
    },
    {
      "leaveTypeId": 2,
      "name": "病假",
      "defaultDays": 3.0,
      "requireAttachment": true,
      "description": "需提供医院证明"
    },
    {
      "leaveTypeId": 3,
      "name": "事假",
      "defaultDays": 3.0,
      "requireAttachment": false,
      "description": "无薪事假"
    },
    {
      "leaveTypeId": 4,
      "name": "婚假",
      "defaultDays": 3.0,
      "requireAttachment": false,
      "description": "结婚假期"
    }
  ],
  "timestamp": "2026-06-16T14:30:00"
}
```

---

### POST /leaves/upload

### 上传请假附件

> **权限**：已登录用户  
> **Content-Type**：`multipart/form-data`

#### 请求

```
POST /api/leaves/upload
Content-Type: multipart/form-data
Authorization: Bearer <JWT>

file: (binary) 病假证明.pdf
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `file` | file | ✅ | 附件文件，支持 JPG/PNG/PDF，≤ 5MB |

#### 成功响应 — `200 OK`

```json
{
  "code": 200,
  "message": "上传成功",
  "data": {
    "fileName": "e3a2b1c9-4d5e-6789-abcd-ef0123456789.pdf",
    "originalName": "病假证明.pdf",
    "url": "https://files.example.com/attachments/2026/06/e3a2b1c9-4d5e-6789-abcd-ef0123456789.pdf",
    "size": 245760,
    "mimeType": "application/pdf"
  },
  "timestamp": "2026-06-16T14:25:00"
}
```

---

## 3. 审批接口

---

### POST /approvals

### 审批申请（通过/驳回）

> **权限**：部门经理（manager）— 仅直属下属的申请可审批  
> **约束**：仅 `pending` 状态的申请可审批；不可重复审批

#### 请求

```
POST /api/approvals
Content-Type: application/json
Authorization: Bearer <JWT>
```

#### 请求体 (JSON) — 通过

```json
{
  "requestId": 1042,
  "action": "approved",
  "comment": "同意，做好工作交接",
  "internalNote": "该员工本月已请假2次"
}
```

#### 请求体 (JSON) — 驳回

```json
{
  "requestId": 1042,
  "action": "rejected",
  "comment": "下周一有重要项目上线，请调整请假日期",
  "internalNote": "项目关键期，非紧急假期建议延期"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `requestId` | Long | ✅ | 申请ID |
| `action` | String | ✅ | 审批动作：`approved`（通过）/ `rejected`（驳回） |
| `comment` | String | 条件必填 | 对外审批意见。`rejected` 时必填；`approved` 时可选。≤300字 |
| `internalNote` | String | ❌ | 内部备注，仅审批方可见，≤300字 |

#### 成功响应（通过）— `200 OK`

```json
{
  "code": 200,
  "message": "审批通过",
  "data": {
    "requestId": 1042,
    "requestNo": "LV-20260616-0042",
    "applicantName": "张三",
    "action": "approved",
    "actionLabel": "已通过",
    "leaveTypeName": "年假",
    "startDate": "2026-06-19",
    "endDate": "2026-06-20",
    "totalDays": 2.0,
    "balanceAfterDeduction": {
      "total": 5.0,
      "used": 3.5,
      "remaining": 1.5
    },
    "comment": "同意，做好工作交接",
    "approvedAt": "2026-06-16T15:20:00"
  },
  "timestamp": "2026-06-16T15:20:00"
}
```

#### 成功响应（驳回）— `200 OK`

```json
{
  "code": 200,
  "message": "已驳回",
  "data": {
    "requestId": 1042,
    "requestNo": "LV-20260616-0042",
    "applicantName": "张三",
    "action": "rejected",
    "actionLabel": "已驳回",
    "leaveTypeName": "年假",
    "startDate": "2026-06-19",
    "endDate": "2026-06-20",
    "totalDays": 2.0,
    "comment": "下周一有重要项目上线，请调整请假日期",
    "rejectedAt": "2026-06-16T15:20:00"
  },
  "timestamp": "2026-06-16T15:20:00"
}
```

#### 失败响应

**① 非直属下属** `403 Forbidden`

```json
{
  "code": 40300,
  "message": "您不是该员工的直属经理，无法审批",
  "data": {
    "applicantId": 1001,
    "applicantManagerId": 2002,
    "currentUserId": 2001
  },
  "timestamp": "2026-06-16T15:20:05"
}
```

**② 申请已被处理** `409 Conflict`

```json
{
  "code": 40901,
  "message": "该申请已被处理，不可重复审批",
  "data": {
    "requestId": 1042,
    "currentStatus": "approved",
    "processedAt": "2026-06-16T14:50:00"
  },
  "timestamp": "2026-06-16T15:20:05"
}
```

**③ 驳回时未填写原因** `400 Bad Request`

```json
{
  "code": 400,
  "message": "驳回申请时，审批意见为必填项",
  "data": {
    "errors": [
      { "field": "comment", "message": "驳回时必须填写审批意见" }
    ]
  },
  "timestamp": "2026-06-16T15:20:05"
}
```

---

### POST /approvals/batch

### 批量审批

> **权限**：部门经理（manager）  
> **约束**：所选申请须均为 `pending` 状态，且申请人须为同一审批人的直属下属

#### 请求

```
POST /api/approvals/batch
Content-Type: application/json
Authorization: Bearer <JWT>
```

#### 请求体 (JSON)

```json
{
  "requestIds": [1042, 1043, 1045],
  "action": "approved",
  "comment": "已阅，统一通过",
  "internalNote": "批量审批，团队成员近期工作量正常"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `requestIds` | Long[] | ✅ | 申请ID数组，最多 20 条 |
| `action` | String | ✅ | `approved` / `rejected` |
| `comment` | String | 条件必填 | 统一审批意见，驳回时必填 |
| `internalNote` | String | ❌ | 内部备注 |

#### 成功响应 — `200 OK`

```json
{
  "code": 200,
  "message": "批量审批完成：成功 2 条，失败 1 条",
  "data": {
    "total": 3,
    "success": 2,
    "failed": 1,
    "results": [
      {
        "requestId": 1042,
        "requestNo": "LV-20260616-0042",
        "applicantName": "张三",
        "success": true,
        "message": "审批通过"
      },
      {
        "requestId": 1043,
        "requestNo": "LV-20260616-0043",
        "applicantName": "李四",
        "success": true,
        "message": "审批通过"
      },
      {
        "requestId": 1045,
        "requestNo": "LV-20260616-0045",
        "applicantName": "王五",
        "success": false,
        "message": "该申请已被处理，不可重复审批"
      }
    ]
  },
  "timestamp": "2026-06-16T15:30:00"
}
```

---

### GET /approvals/pending

### 查询待审批列表

> **权限**：部门经理（manager）— 返回直属下属待审批申请 + 本人提交的出差（如适用）

#### 请求

```
GET /api/approvals/pending?page=1&size=10
Authorization: Bearer <JWT>
```

#### 查询参数

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `requestType` | String | ❌ | 筛选类型：`leave`（请假）/ `business_trip`（出差）；不传=全部 |
| `page` | int | ❌ | 页码，默认 `1` |
| `size` | int | ❌ | 每页条数，默认 `10` |
| `sort` | String | ❌ | 排序：`submittedAt,asc`（默认）/ `urgentFirst` |

#### 成功响应 — `200 OK`

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "pendingCount": 5,
    "records": [
      {
        "requestType": "leave",
        "requestId": 1042,
        "requestNo": "LV-20260616-0042",
        "applicantName": "张三",
        "applicantDepartment": "研发部",
        "applicantAvatar": "https://files.example.com/avatars/zhangsan.jpg",
        "leaveTypeName": "年假",
        "startDate": "2026-06-19",
        "endDate": "2026-06-20",
        "totalDays": 2.0,
        "reason": "个人事务处理",
        "balanceInfo": {
          "total": 5.0,
          "used": 1.5,
          "remaining": 3.5
        },
        "submittedAt": "2026-06-16T14:30:00",
        "waitingHours": 0.8
      },
      {
        "requestType": "leave",
        "requestId": 1043,
        "requestNo": "LV-20260616-0043",
        "applicantName": "李四",
        "applicantDepartment": "研发部",
        "leaveTypeName": "病假",
        "startDate": "2026-06-17",
        "endDate": "2026-06-18",
        "totalDays": 2.0,
        "reason": "身体不适，需就医",
        "hasAttachment": true,
        "balanceInfo": {
          "total": 3.0,
          "used": 0.0,
          "remaining": 3.0
        },
        "submittedAt": "2026-06-16T10:00:00",
        "waitingHours": 5.3
      }
    ],
    "total": 5,
    "page": 1,
    "size": 10,
    "pages": 1
  },
  "timestamp": "2026-06-16T15:30:00"
}
```

---

## 4. 接口速查表

| 方法 | URL | 权限 | 说明 |
|------|-----|------|------|
| `POST` | `/api/leaves` | 员工/经理 | 提交请假申请 |
| `GET` | `/api/leaves` | 员工/经理 | 查询我的申请列表（分页） |
| `GET` | `/api/leaves/{id}` | 员工/经理 | 查看申请详情 |
| `DELETE` | `/api/leaves/{id}` | 员工 | 撤回申请 |
| `GET` | `/api/leaves/balance` | 员工/经理 | 查询个人请假额度 |
| `GET` | `/api/leaves/types` | 员工/经理 | 查询可用的请假类型 |
| `POST` | `/api/leaves/upload` | 员工/经理 | 上传请假附件 |
| `POST` | `/api/approvals` | 经理 | 审批申请（通过/驳回） |
| `POST` | `/api/approvals/batch` | 经理 | 批量审批 |
| `GET` | `/api/approvals/pending` | 经理 | 查询待审批列表 |

## 5. 请假类型 ID 参考

| leaveTypeId | 名称 | 默认额度 | 需附件 | 说明 |
|-------------|------|---------|--------|------|
| 1 | 年假 | 5.0 天 | 否 | 法定带薪年假 |
| 2 | 病假 | 3.0 天 | 是 | 需上传医院证明 |
| 3 | 事假 | 3.0 天 | 否 | 无薪事假 |
| 4 | 婚假 | 3.0 天 | 否 | 结婚假期 |
| 5 | 产假 | 98.0 天 | 否 | 法定产假 |
| 6 | 丧假 | 3.0 天 | 否 | 直系亲属丧事 |
| 7 | 调休 | 0.0 天 | 否 | 加班调休 |
