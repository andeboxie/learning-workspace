# 项目名：java_components
## 项目介绍
这是一个基于java的组件库，包含了常用的java组件。
目前包含组件:
当前开发组件: auth
目标开发组件: dbcp, cache, log等
项目结构如下：
```
java_components
├── auth # 认证组件
│   ├── auth-core
│   │   ├── src
│   │   │   ├── main
│   │   │   │   ├── java
│   │   │   │   │   ├── com.example.auth
│   │   │   │   │   │   ├── core
│   │   │   │   │   │   │   ├── SecureRandomTokenGeneratorTest.java # 安全随机数生成器测试
│   │   │   │   │   │   │   ├── TokenGenerator.java # 令牌生成器
├── test
│   ├── auth-core
│   │   ├── src
│   │   │   ├── main
│   │   │   │   ├── java
│   │   │   │   │   ├── com.example.auth
│   │   │   │   │   │   ├── core
│   │   │   │   │   │   │   ├── TokenGeneratorTest.java # 令牌生成器测试
```
## 组件介绍
### auth
- auth-core: 认证组件的核心模块，包含了认证相关的类和方法。
- test: 认证组件的测试模块，包含了认证相关的测试类。
- TokenGenerator: 令牌生成器，用于生成安全的令牌。
- SecureRandomTokenGeneratorTest: 安全随机数生成器测试，用于测试安全随机数生成器的功能。
- TokenGeneratorTest: 令牌生成器测试，用于测试令牌生成器的功能。

## 项目依赖
- junit: 用于测试的java库。

## 项目结构
- java_components: 项目根目录，包含了项目的代码和资源。
- auth: 认证组件目录，包含了认证相关的代码和资源。
- test: 测试目录，包含了测试相关的代码和资源。

## 安装依赖
```
mvn install
```

## 运行测试
```
mvn test
```
## 项目运行
```
mvn exec:java -Dexec.mainClass="com.example.auth.TokenGenerator"
```

## 项目运行结果
- 令牌生成器: 生成安全的令牌。

## 技术栈
- java: 用于编写和运行java代码。
- maven: 用于构建和管理项目依赖。
- junit: 用于测试java代码。
- lombok: 用于简化java代码的编写。
- log4j2: 用于日志记录。
- commons-lang3: 用于提供常用的java工具类。
- commons-collections: 用于提供常用的java集合工具。
- commons-beanutils: 用于提供常用的java bean工具。
- commons-dbcp: 用于提供常用的java数据库连接池。

## 12-31 验收标准
- 令牌生成器: 生成安全的令牌。
- 安全随机数生成器: 生成安全的随机数。
- 令牌生成器测试: 测试令牌生成器的功能。
- 安全随机数生成器测试: 测试安全随机数生成器的功能。
- redis缓存: 缓存令牌，提高性能。
- 日志记录: 记录令牌生成器的运行日志。
- 异常处理: 处理令牌生成器的异常情况。
- 数据库连接池: 提供数据库连接池，提高数据库连接效率。
- es索引: 提供es索引，提高查询效率。
- Quartz 任务: 提供定时任务，用于定时执行令牌生成器。
- xxl-job: 提供任务调度，用于管理定时任务。
- jwt: 提供jwt令牌，用于认证和授权。
- vue3: 提供vue3组件，用于在前端使用。
- 全链路走通: 从前端到后端，包括数据库、缓存、定时任务、任务调度、jwt令牌等，都能正常工作。
- 其他组件: 其他组件，如dbcp、cache等，都能正常工作。