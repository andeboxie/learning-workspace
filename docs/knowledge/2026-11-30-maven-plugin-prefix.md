# Maven 前缀解析顺序
## 解决什么问题
- 把插件全坐标映射为短前缀,命令行可短写
## 不用它会怎么样
- 必须全链路写groupId:artifactId:version,易错且不可读
## 上下游衔接
- Maven拿前缀 -> 查当前项目pluginManagement/plugins -> 查setting.xml pluginGroups -> 查默认值(apache/codehaus) -> 命中则解析坐标插件,未命中报错
## 反例
- 在无pom目录执行 `mvn spring-boot:run` 在空目录跑 -> 前缀命中不了 -> 报`No plugin found for prefix 'spring-boot'`
- `mvn clean` 在空目录跑 → 前缀`clean` 能命中 默认组 → 报的是`The goal you specified requires a project to execute but there is no POM in this directory`
