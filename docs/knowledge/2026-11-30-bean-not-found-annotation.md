# 解决什么问题：
- @Repository/@Service/@Controller 这类构造型注解让组件扫描把类注册为 bean，供依赖注入
# 缺了会怎样：
-编译照常通过（编译器不校验注解），启动时注入方报 No qualifying bean of type，容器起不来
# 上下游衔接：
-组件扫描根（启动类所在包）先圈定搜索范围 → 扫描器只登记带注解的类 → TaskController 构造器按类型找 bean
# 反例：
- Terminal#4-143，TaskRepository 漏了 @Repository，Tomcat 初始化成功后 context 刷新取消，exit code 1