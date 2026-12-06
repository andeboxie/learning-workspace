# 登录闭环设计（12-06 计划欠账）

日期：2026-12-06
状态：已评审定稿
范围决策：方案 C（登录 + 路由守卫 + 完整登出闭环，后端补 logout 端点）
前置依赖：12-05 已销账（auth-core 组件 + java_project 接入 + 四用例验收，e2c8a23/fe4060c）

## 一、后端：logout 端点

- 契约：POST /api/auth/logout，需 Authorization: Bearer <token>，成功返回 204 无内容
- 不加入 WebConfig 放行名单：由 AuthInterceptor 先行校验（无效 token 返回 401 "token 不存在或已失效"），语义为拿失效 token 登出应被拒绝
- AuthController 新增方法：@RequestHeader 取 Authorization 头，截取 Bearer 后的 token 调 authFacade.logout(token)，返回 ResponseEntity.noContent()
- WebConfig 零改动（/api/** 拦截已覆盖），组件库零改动（logout 组件层已实现且 TDD 覆盖）

## 二、前端：token 存取模块（新建）

| 文件 | 职责 | 边界 |
|---|---|---|
| src/auth/token.ts | localStorage 读写清 + hasToken() | 纯函数，不依赖 axios/router，守卫与拦截器共用 |
| src/api/auth.ts | login()/logout() HTTP 调用 | 只管网络，不管存储 |

- 存储键统一常量；值为登录响应原样 {token, userId, expireTime}（userId 本轮不消费，留后续迭代）
- 存储选型：localStorage（决策 Q2 选 A）——过期与失效职责在服务端（12-05 已验"token 不存在或已失效"分支），前端只判断有无 + 401 兜底

## 三、前端：axios 拦截器（修改 src/api/tasks.ts）

- 请求拦截器：有 token 注入 Authorization: Bearer <token>
- 响应拦截器 401 分支：
  1. 请求地址为 /auth/login：不跳转，错误抛回登录页显示后端 message（"用户名或密码错误"透传）
  2. 其他业务请求：清 token + 跳 /login（会话失效自动踢回）
- 预登记坑：登录页自身 401 绝不能触发跳转（防错误提示被吞 + 重定向循环）

## 四、前端：路由守卫 + 登录页 + 导航

- router/index.ts：新增 /login 路由 + beforeEach 守卫
  - 未登录访问业务页 → 重定向 /login
  - 已登录访问 /login → 重定向 /tasks
  - 免检名单即 /login 自身（结构性放行，对应后端 excludePathPatterns 同款坑）
- pages/Login.vue：@ui 四件套（Form/FormItem/Input/Button），写法照 TaskForm 模式（规则注册在 Form 上，username/password 均 required）；成功存 token 跳 /tasks；失败显示后端 message
- App.vue：nav 登录态展示——有 token 显"登出"按钮（调 logout API → 清 token → 跳 /login），无 token 显"登录"链接

范围纪律：TaskForm 的 userId: 1 硬编码不动（已完成功能不碰），userId 与会话集成留后续迭代。

## 五、验收清单

| # | 用例 | 预期 |
|---|---|---|
| B1 | 带合法 token 调 logout | 204；再拿该 token 访问 /api/tasks 返回 401（session 真销毁） |
| B2 | 无 token 调 logout | 401 "缺少 Authorization: Bearer 头" |
| F1 | 未登录访问 /tasks | 重定向 /login |
| F2 | admin/admin123 登录 | 跳 /tasks，列表正常加载 |
| F3 | 刷新页面 | 仍登录（localStorage 生效） |
| F4 | 错误密码 | 页面显示错误信息，不跳转 |
| F5 | 后端重启后刷新页面 | 业务请求 401，自动踢回 /login |
| F6 | 点登出 | 跳 /login；手动回 /tasks 被守卫拦截 |
| T1 | vue-tsc -b | 全绿 |

## 提交计划（四连，自底向上）

1. 后端 logout 端点（AuthController）
2. 前端 token 模块 + axios 拦截器
3. 登录页 + 路由守卫 + 导航登录态
4. 日报销账归档