# Java 入门课程讲义（中文版）

> 参考：上海交通大学计算机学院（网络空间安全学院、密码学院）Java 课程大纲，
> 以及《Java 程序设计教程》（Deitel 著，清华大学出版社）的章节体系。
> 本讲义为面向零基础学习者的**原创中文讲解**，用于按章节快速通读 Java 核心知识，
> 不替代原版教材，也不包含教材原文。

---

## 学习说明

- 适合人群：从零开始学习 Java 的读者。
- 使用方式：**先通读每章讲解建立整体印象，再动手敲代码验证**。
- 环境要求：JDK 17 或 JDK 21（本仓库使用 JDK 21），IDE 可用 IntelliJ IDEA / VS Code。
- 每章结构：概念 → 关键点 → 代码示例 → 小结。

---

## 第 1 章　Java 概述与环境搭建

### 1.1 Java 是什么

Java 是一门**面向对象**、**跨平台**的高级编程语言。它的核心思想是“一次编写，到处运行”
（Write Once, Run Anywhere）：源代码编译成字节码（`.class`），再由 Java 虚拟机（JVM）
在不同操作系统上执行。

### 1.2 Java 的三大平台

| 平台 | 全称 | 用途 |
|---|---|---|
| Java SE | Standard Edition | 标准版，桌面与基础开发 |
| Java EE / Jakarta EE | Enterprise Edition | 企业级 Web 后端 |
| Java ME | Micro Edition | 嵌入式/移动设备（已较少使用） |

### 1.3 JDK、JRE、JVM 的关系

- **JVM**：Java 虚拟机，负责执行字节码。
- **JRE**：运行环境 = JVM + 核心类库，只能运行程序。
- **JDK**：开发工具包 = JRE + 编译器 `javac` 等工具，开发者需要它。

### 1.4 环境搭建与验证

```bash
java -version
javac -version
```

### 1.5 第一个程序的编译与运行

```bash
javac Hello.java   # 生成 Hello.class
java Hello         # 运行
```

**小结**：Java 跨平台依赖 JVM；开发需要 JDK；程序流程是“源码 → 字节码 → 运行”。

---

## 第 2 章　第一个 Java 程序

### 2.1 程序结构

```java
public class Hello {
    public static void main(String[] args) {
        System.out.println("你好，Java！");
    }
}
```

关键点：
- 文件名必须与 `public class` 的类名一致（`Hello.java`）。
- `main` 方法是程序入口，签名固定。
- `System.out.println(...)` 向控制台输出一行。

### 2.2 注释

```java
// 单行注释
/* 多行注释 */
/** 文档注释，可被 javadoc 生成文档 */
```

**小结**：一个 Java 程序由类组成，`main` 是入口，输出用 `System.out`。

---

## 第 3 章　基本数据类型与运算符

### 3.1 八种基本类型

| 类型 | 大小 | 示例 |
|---|---|---|
| `byte` | 8 位 | `byte b = 100;` |
| `short` | 16 位 | `short s = 1000;` |
| `int` | 32 位 | `int i = 42;` |
| `long` | 64 位 | `long l = 42L;` |
| `float` | 32 位 | `float f = 3.14f;` |
| `double` | 64 位 | `double d = 3.14;` |
| `char` | 16 位 | `char c = 'A';` |
| `boolean` | — | `boolean ok = true;` |

### 3.2 变量与常量

```java
int age = 18;          // 变量
final double PI = 3.14; // 常量，不可修改
```

### 3.3 常用运算符

- 算术：`+ - * / %`
- 关系：`== != > < >= <=`
- 逻辑：`&& || !`
- 赋值：`= += -= *= /=`
- 自增自减：`i++`、`--i`

### 3.4 类型转换

```java
int a = 10;
double b = a;        // 自动（隐式）转换
int c = (int) 3.99;  // 强制转换，结果为 3（截断小数）
```

**小结**：掌握 8 种基本类型、变量/常量、运算符与类型转换是写程序的基础。

---

## 第 4 章　控制结构（一）：条件判断

### 4.1 if / else

```java
int score = 85;
if (score >= 90) {
    System.out.println("优秀");
} else if (score >= 60) {
    System.out.println("及格");
} else {
    System.out.println("不及格");
}
```

### 4.2 三元运算符

```java
String result = (score >= 60) ? "通过" : "未通过";
```

### 4.3 switch 选择

```java
int day = 3;
switch (day) {
    case 1 -> System.out.println("星期一");
    case 2 -> System.out.println("星期二");
    default -> System.out.println("其他");
}
```

**小结**：条件结构让程序能根据数据做出选择；优先使用清晰的 `if/else` 或 `switch`。

---

## 第 5 章　控制结构（二）：循环

### 5.1 while 循环

```java
int i = 1;
while (i <= 5) {
    System.out.println(i);
    i++;
}
```

### 5.2 do-while 循环（至少执行一次）

```java
int n = 0;
do {
    System.out.println(n);
    n++;
} while (n < 3);
```

### 5.3 for 循环

```java
for (int i = 0; i < 5; i++) {
    System.out.println("第 " + i + " 次");
}
```

### 5.4 增强 for（遍历数组/集合）

```java
int[] numbers = {1, 2, 3, 4};
for (int num : numbers) {
    System.out.println(num);
}
```

### 5.5 break 与 continue

- `break`：跳出整个循环。
- `continue`：跳过本次，进入下一次。

**小结**：循环用于重复执行；`for` 适合已知次数，`while` 适合未知次数。

---

## 第 6 章　方法与递归

### 6.1 定义与调用

```java
public static int add(int a, int b) {
    return a + b;
}

public static void main(String[] args) {
    int sum = add(3, 5); // 8
}
```

### 6.2 方法重载（Overload）

同名方法，参数列表不同：

```java
int add(int a, int b) { return a + b; }
double add(double a, double b) { return a + b; }
```

### 6.3 递归

方法调用自身，必须有终止条件：

```java
int factorial(int n) {
    if (n <= 1) return 1;      // 终止条件
    return n * factorial(n - 1);
}
```

**小结**：方法用于复用逻辑；重载按参数区分；递归要有终止条件，否则栈溢出。

---

## 第 7 章　数组

### 7.1 声明与创建

```java
int[] scores = new int[5];         // 默认值 0
int[] nums = {90, 80, 70};         // 字面量初始化
int first = nums[0];               // 访问元素
```

### 7.2 长度与遍历

```java
for (int i = 0; i < nums.length; i++) {
    System.out.println(nums[i]);
}
```

### 7.3 二维数组

```java
int[][] matrix = {
    {1, 2, 3},
    {4, 5, 6}
};
System.out.println(matrix[1][2]); // 6
```

### 7.4 常用操作

- 排序：`java.util.Arrays.sort(arr)`
- 转字符串：`Arrays.toString(arr)`
- 拷贝：`Arrays.copyOf(arr, len)`

**小结**：数组是定长容器；通过下标访问；`Arrays` 工具类提供常用操作。

---

## 第 8 章　面向对象基础：类与对象

### 8.1 类与对象

- **类**：模板/蓝图。
- **对象**：根据类创建出来的实例。

```java
public class Person {
    private String name;
    private int age;

    public Person(String name, int age) {   // 构造方法
        this.name = name;
        this.age = age;
    }

    public String getName() { return name; }
    public void setAge(int age) { this.age = age; }

    public void sayHello() {
        System.out.println("你好，我是 " + name);
    }
}
```

```java
Person p = new Person("小明", 18);
p.sayHello();
```

### 8.2 封装

用 `private` 隐藏字段，用 `public` 的 getter/setter 访问，保护数据。

### 8.3 成员变量 vs 局部变量

- 成员变量：属于对象，有默认值。
- 局部变量：在方法内声明，必须显式初始化。

**小结**：面向对象的核心是“类 + 对象 + 封装”；构造方法负责初始化对象。

---

## 第 9 章　面向对象进阶：继承

### 9.1 继承

子类继承父类的属性和方法，实现代码复用。

```java
public class Animal {
    public void eat() {
        System.out.println("动物在吃东西");
    }
}

public class Dog extends Animal {
    public void bark() {
        System.out.println("汪汪");
    }
}
```

```java
Dog d = new Dog();
d.eat();   // 继承自父类
d.bark();  // 子类自己的方法
```

### 9.2 super 关键字

调用父类构造方法或方法：

```java
public class Cat extends Animal {
    public Cat() {
        super(); // 调用父类构造方法
    }
}
```

### 9.3 方法重写（Override）

子类重新定义父类方法：

```java
@Override
public void eat() {
    System.out.println("猫在吃鱼");
}
```

**小结**：继承用 `extends`；`super` 访问父类；重写是运行时多态的基础。

---

## 第 10 章　面向对象进阶：多态、抽象类与接口

### 10.1 多态

父类引用指向子类对象，运行时调用子类重写的方法：

```java
Animal a = new Dog();
a.eat(); // 实际执行 Dog 的 eat（若已重写）
```

### 10.2 抽象类

不能实例化，用于定义“半成品”模板：

```java
abstract class Shape {
    abstract double area(); // 抽象方法，子类必须实现
}
```

### 10.3 接口

定义一组行为规范，类通过 `implements` 实现：

```java
interface Flyable {
    void fly();
}

class Bird implements Flyable {
    public void fly() {
        System.out.println("鸟在飞");
    }
}
```

### 10.4 抽象类 vs 接口

| 对比 | 抽象类 | 接口 |
|---|---|---|
| 关键字 | `abstract class` | `interface` |
| 继承 | 单继承 | 可多实现 |
| 构造方法 | 有 | 无 |
| 适用场景 | 共享代码/模板 | 定义能力规范 |

**小结**：多态让程序更灵活；抽象类与接口用于面向接口编程。

---

## 第 11 章　字符串与字符

### 11.1 String 的不可变性

```java
String s = "Java";
s = s + " 21"; // 实际创建了新字符串
```

### 11.2 常用方法

```java
String s = "Hello";
s.length();          // 5
s.charAt(0);         // 'H'
s.substring(1, 3);   // "el"
s.toUpperCase();     // "HELLO"
s.equals("Hello");   // true
s.contains("ell");   // true
```

### 11.3 StringBuilder（可变、拼接高效）

```java
StringBuilder sb = new StringBuilder();
for (int i = 0; i < 5; i++) {
    sb.append(i);
}
String result = sb.toString(); // "01234"
```

### 11.4 字符串比较

- `==` 比较引用地址。
- `equals()` 比较内容（推荐）。

**小结**：`String` 不可变，频繁拼接用 `StringBuilder`，比较内容用 `equals`。

---

## 第 12 章　异常处理

### 12.1 异常体系

- `Throwable`
  - `Error`（严重问题，一般不处理）
  - `Exception`
    - `RuntimeException`（运行时异常）
    - 其他受检异常（checked）

### 12.2 try / catch / finally

```java
try {
    int x = 10 / 0;
} catch (ArithmeticException e) {
    System.out.println("除数不能为零：" + e.getMessage());
} finally {
    System.out.println("无论如何都会执行");
}
```

### 12.3 自定义异常

```java
class InvalidAgeException extends RuntimeException {
    public InvalidAgeException(String msg) { super(msg); }
}
```

**小结**：异常分离正常逻辑与错误处理；受检异常必须处理，运行时异常可选择性处理。

---

## 第 13 章　集合框架

### 13.1 为什么需要集合

数组长度固定，集合可动态增长，提供丰富操作。

### 13.2 List（有序、可重复）

```java
List<String> list = new ArrayList<>();
list.add("Java");
list.add("Python");
String first = list.get(0);
```

### 13.3 Set（不可重复）

```java
Set<String> set = new HashSet<>();
set.add("A");
set.add("A"); // 重复，不生效
```

### 13.4 Map（键值对）

```java
Map<String, Integer> ages = new HashMap<>();
ages.put("小明", 18);
int age = ages.get("小明");
```

### 13.5 泛型

`List<String>` 中的 `<String>` 指定元素类型，保证类型安全。

**小结**：List/Set/Map 是最常用的三种集合；泛型让集合更安全。

---

## 第 14 章　输入输出（I/O）与文件

### 14.1 控制台输入

```java
import java.util.Scanner;

Scanner sc = new Scanner(System.in);
System.out.print("请输入姓名：");
String name = sc.nextLine();
System.out.println("你好，" + name);
```

### 14.2 读写文件

```java
import java.nio.file.*;

// 写文件
Files.writeString(Path.of("hello.txt"), "你好，文件！");

// 读文件
String content = Files.readString(Path.of("hello.txt"));
```

### 14.3 流的分类

- 字节流：`InputStream` / `OutputStream`
- 字符流：`Reader` / `Writer`

**小结**：`Scanner` 读控制台；`Files` 工具类简化文件读写；理解字节流与字符流。

---

## 第 15 章　多线程基础

### 15.1 进程与线程

- 进程：独立运行的程序实例。
- 线程：进程内的执行单元，共享进程资源。

### 15.2 创建线程

```java
Thread t = new Thread(() -> {
    System.out.println("子线程运行中");
});
t.start();
```

### 15.3 线程同步

多个线程访问共享数据时，用 `synchronized` 保证安全：

```java
synchronized void increment() {
    count++;
}
```

### 15.4 ExecutorService（线程池）

```java
ExecutorService pool = Executors.newFixedThreadPool(4);
pool.submit(() -> System.out.println("任务执行"));
pool.shutdown();
```

**小结**：多线程提升并发能力；注意共享数据安全；生产环境优先用线程池。

---

## 第 16 章　常用类与 API

- `java.lang`：`String`、`Math`、`System`、`Object`、包装类（`Integer`、`Double`…）
- `java.util`：集合、`Arrays`、`Collections`、`Optional`、`Random`
- `java.time`：`LocalDate`、`LocalDateTime`、`Duration`
- `java.util.function`：`Function`、`Supplier`、`Consumer` 等函数式接口

### 16.1 包装类与自动装箱

```java
Integer a = 100;      // 自动装箱 int -> Integer
int b = a;            // 自动拆箱 Integer -> int
```

### 16.2 Optional（避免空指针）

```java
Optional<String> opt = Optional.ofNullable(getName());
String name = opt.orElse("默认值");
```

**小结**：熟练使用标准库能显著提高开发效率；`Optional`、`java.time` 是现代 Java 常用工具。

---

## 第 17 章　综合实践与学习路线

### 17.1 建议的练习顺序

1. 基本语法：变量、分支、循环、方法。
2. 数组与字符串处理。
3. 面向对象：类、继承、多态、接口。
4. 异常处理与集合框架。
5. 文件 I/O 与多线程。
6. 小项目：学生管理系统、图书管理、简单计算器等。

### 17.2 面向面试/进阶的方向

- Java 21 新特性：`record`、`sealed`、模式匹配、文本块、虚拟线程。
- 并发编程：`CompletableFuture`、`BlockingQueue`、锁机制。
- JVM 内存模型与垃圾回收。
- 数据结构与算法（数组、链表、哈希表、树、图、排序、查找）。

### 17.3 学习建议

- **多写代码**：看懂 ≠ 会写，每章至少动手实现一遍示例。
- **善用调试**：打断点、看变量、读堆栈。
- **读官方文档**：Oracle Java 文档与 JDK API。
- **循序渐进**：先掌握 SE 核心，再学集合源码、并发、框架。

---

## 附：本仓库相关文件

- `src/main/java/com/interview/java21/` —— 配套 Java 21 示例代码
- `EXERCISES.md` —— 每周练习题
- `README.md` —— 学习路线总览

> 说明：本讲义为学习用的原创中文资料，用于快速通读 Java 各章核心知识；
> 如需教材原文，请通过清华大学出版社等正规渠道获取正版图书。
