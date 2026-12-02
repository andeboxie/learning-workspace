# HTTP 状态码语义：200/204/400/404 与幂等派 DELETE

日期：2026-12-02
触发场景：PUT/DELETE 收尾验收时"返回什么码、带不带 body"的派系选择

## 四行法

- 解决什么问题：REST 接口每个响应都要回答两个问题——结果如何（状态码）和结果是什么（body）。200 带 body 表示"成功且这是结果"；204 表示"成功且没有任何内容可返回"；400 表示"客户端参数错"；404 表示"资源不存在"。幂等派 DELETE 选择两次请求都返回 200，用 body 的 deleted 布尔区分"删了"和"本来就没有"。
- 不用会怎样：混用状态码客户端就无法编程——PUT /tasks/999 返回 400，前端分不清该改参数还是换 id；错误体配 200（状态撒谎），axios 等客户端的错误分支根本不会触发；DELETE 用 204 则第二次删除无法表达"幂等但没东西删"的语义。
- 上下游衔接：上承 @RestControllerAdvice（IllegalArgumentException 统一转 400 需 @ResponseStatus(HttpStatus.BAD_REQUEST)，否则默认 200）；下承 12-03 Vue3 页面 axios 联调——非 2xx 会进 catch 分支，状态码错了前端错误处理直接失效。
- 一个反例：PUT /api/tasks/999 抛 IllegalArgumentException("任务不存在") 返回 200+错误体——双重错误：资源不存在该是 404 不是 400，而 200 让前端以为成功了。正确做法：Controller 里 findById 判 null 后 ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("任务不存在", 404))。

## 当前欠账对照（代码未落地项）

| 验收点 | 应该是 | 当前是 |
|---|---|---|
| PUT 成功 | 200 + 回查完整对象（updated_at 刷新） | 200 空体 |
| DELETE 成功 | 200 + {id, deleted:true/false} | 200 空体 |
| PUT 不存在的 id | 404 + 三字段错误体 | 200 + 三字段错误体（双错） |
| 非法 POST | 400 + 三字段错误体 | 200 + 三字段错误体（advice 缺注解） |