# umath

Java 8+ 无符号整数库。核心包提供基本类型运算、无符号数组和 `U8` 到 `U128` 的不可变值类型，零运行时依赖。

## 快速上手

用 JDK 21 或 25 运行 `./gradlew :umath:publishToMavenLocal`，然后在使用方的 Gradle 项目中引入核心库。

<!-- x-release-please-start-version -->
```kotlin
repositories { mavenLocal() }

dependencies {
    implementation("dev.gateguardian:umath:0.1.0")
}
```
<!-- x-release-please-end -->

### 用值类型表达位宽

用 `U32` 读取图片的宽和高，`wideningMul` 保留完整的 64 位乘积。像素数超出 Java `int` 范围时，`tryToInt()` 返回空值。

```java
import dev.gateguardian.umath.U32;
import dev.gateguardian.umath.U64;
import java.util.OptionalInt;

class ImageHeader {
    static OptionalInt capacity(byte[] header) {
        U32 width = U32.readBE(header, 0);
        U32 height = U32.readBE(header, U32.BYTES);
        U64 pixels = width.wideningMul(height);
        return pixels.tryToInt();
    }
}
```

### 用 UMath 操作原始位

`UMath.readU32BE` 读出原始 `int`，`U32.readBE` 读出 `U32` 对象。下面用基本类型计算同一幅图片的像素数，最后转成无符号十进制文本。

```java
import dev.gateguardian.umath.UMath;
import dev.gateguardian.umath.annotation.Unsigned;

class RawHeader {
    static String pixelCount(byte[] header) {
        @Unsigned int width = UMath.readU32BE(header, 0);
        @Unsigned int height = UMath.readU32BE(header, Integer.BYTES);
        @Unsigned long pixels = UMath.wideningMul(width, height);
        return UMath.toUnsignedString(pixels);
    }
}
```

算术重载按参数类型决定位宽。对 `byte b` 做 8 位除法用 `UMath.div(b, (byte) 2)`。直接传入 `2` 会选择 32 位重载并对 `b` 做符号扩展。如果想扩大位宽，显式写出 `UMath.toUnsignedInt(b)`。

### 用 Unsigned 简写常量

五种位宽各有两个短工厂。静态导入工厂方法可以和 `@Unsigned` 注解一起使用。

- 按数值构造时，`u32(42)` 等价于 `U32.of(42)`。这组工厂都接收 `long`，超出目标范围时抛出 `IllegalArgumentException`。
- 按原始位构造时，`u64Bits(-1L)` 等价于 `U64.fromBits(-1L)`，表示 2⁶⁴ − 1。`Bits` 工厂接收与目标同宽的原始位，`u128Bits(hi, lo)` 依次接收高、低两个 `long`。

```java
import static dev.gateguardian.umath.Unsigned.u32;
import static dev.gateguardian.umath.Unsigned.u32Bits;

import dev.gateguardian.umath.U32;
import dev.gateguardian.umath.U64;
import dev.gateguardian.umath.annotation.Unsigned;

class Sizes {
    static final U64 HD_PIXELS = u32(1920).wideningMul(u32(1080));

    static U32 width(@Unsigned int bits) {
        return u32Bits(bits);
    }
}
```

升级旧版快照时，调用过 `u8(int)`、`u16(int)` 的代码需重新编译，这两个方法现接收 `long`。文本改用 `U128.parse(text)`，两个 `U64` 改用 `U128.fromLimbs(hi, lo)`，两个原始 `long` 仍用 `u128Bits(hi, lo)`。

## 常用操作

### 数值转换

无损转换直接返回目标类型。缩窄时，`tryTo*` 在数值超出范围时返回空结果，`truncateTo*` 只保留目标位宽的低位。

| 操作 | 示例 | 结果 |
| --- | --- | --- |
| 无损扩宽 | `U32.MAX.toU64()` | `U64`，值为 4294967295 |
| 转为 Java 基本类型 | `U8.MAX.toShort()` | `short`，值为 255 |
| 尝试缩窄 | `U32.MAX.tryToInt()`、`U32.MAX.tryToU16()` | 分别返回空的 `OptionalInt`、`Optional<U16>` |
| 保留低位 | `U32.MAX.truncateToU16()` | `U16.MAX` |
| 取原始位 | `U32.MAX.bits()` | `int`，值为 `-1` |

### 溢出与失败

| 加减乘策略 | 示例 | 结果 |
| --- | --- | --- |
| 回绕 | `U64.MAX.wrappingAdd(U64.ONE)` | `U64.ZERO` |
| 饱和 | `U64.MAX.saturatingAdd(U64.ONE)` | `U64.MAX` |
| 抛出异常 | `U64.MAX.strictAdd(U64.ONE)` | `ArithmeticException` |
| 尝试运算 | `U64.MAX.tryAdd(U64.ONE)` | 空的 `Optional<U64>` |

值类型的 `try*` 方法以空的 `Optional`、`OptionalInt` 或 `OptionalLong` 表示失败。除数为零时 `tryDiv` 和 `tryRem` 返回空结果，移位距离超出 `[0, BITS)` 时 `tryShl` 和 `tryShr` 返回空结果。

基本类型的 `UMath.checked*` 将 8、16 位结果扩宽到 `int`，将 32 位结果扩宽到 `long`，以便区分合法的全 1 位模式和失败值 `-1`。例如 `UMath.checkedAdd(-2, 1)` 返回 `4294967295L`，而 `UMath.checkedAdd(-1, 1)` 返回 `-1L`。64 位运算可用 `willAddOverflow`、`willSubUnderflow`、`willMulOverflow` 预判。

### 有符号偏移与差值

`saturatingAdd` 把两个参数都当作无符号数。偏移量可正可负时，用 `saturatingAddSigned` 将结果限制在当前位宽内，或用 `tryAddSigned` 检查是否越界。

| 操作 | 值类型 | 基本类型 | 结果 |
| --- | --- | --- | --- |
| 加上有符号偏移 | `u64(100).saturatingAddSigned(-24)` | `UMath.saturatingAddSigned(100L, -24)` | 76 |
| 越界时饱和 | `u64(10).saturatingAddSigned(-20)` | `UMath.saturatingAddSigned(10L, -20)` | 0 |
| 越界时返回空值 | `u64(10).tryAddSigned(-20)` | — | 空的 `Optional<U64>` |
| 保留方向的差值 | `u64(10).trySignedDiff(u64(30))` | — | `OptionalLong` 中的 −20 |
| 绝对差值 | `u64(10).absDiff(u64(30))` | `UMath.absDiff(10L, 30L)` | 20 |

`a.trySignedDiff(b)` 计算 `a - b`。`U8`、`U16`、`U32` 接受 `int` 偏移，差值用 `OptionalInt` 表示。`U64`、`U128` 接受 `long` 偏移，差值用 `OptionalLong` 表示。差值超出对应有符号类型范围时返回空值。

### 整数平方根、对数与倍数

| 操作 | 值类型 | 基本类型 | 结果 |
| --- | --- | --- | --- |
| 整数平方根 | `U64.MAX.isqrt()` | `UMath.isqrt(-1L)` | 4294967295 |
| 以 2 为底的对数 | `u32(1024).ilog2()` | `UMath.ilog2(1024)` | 10 |
| 以 10 为底的对数 | `u32(999).ilog10()` | `UMath.ilog10(999)` | 2 |
| 判断倍数 | `u32(12).isMultipleOf(u32(4))` | `UMath.isMultipleOf(12, 4)` | `true` |
| 向上对齐 | `u32(13).nextMultipleOf(u32(4))` | `UMath.nextMultipleOf(13, 4)` | 16 |

平方根和对数都向下取整。`isqrt()` 保持原位宽，零的平方根为零。`ilog2()` 和 `ilog10()` 返回 `int`，输入为零时抛出 `ArithmeticException`。`isMultipleOf` 允许参数为零，只有零是零的倍数。

### 读写与数组

- `U16` 到 `U128` 用 `readBE`、`writeBE` 读写大端数据，用 `readLE`、`writeLE` 读写小端数据。`UMath` 和 `UnsignedMemory` 在端序前标明位宽，如 `readU32BE`。`ByteBuffer` 读写使用绝对字节偏移，遵守 `limit`，保留位置、上限和字节序。
- `U8` 到 `U128` 均可用 `decimalLength()` 计算十进制长度，用 `writeAscii` 或 `writeFixedHexAscii` 写入已有数组。定宽十六进制需要 `2 * BYTES` 字节。文本写入和 `U128` 二进制写入都会先检查完整目标区间，空间不足时不会留下部分结果。
- `UnsignedArrays.binarySearch` 使用与 `sort` 相同的无符号顺序。命中时返回数组下标，未命中时返回 `-插入点 - 1`，子区间也使用绝对下标。

## 模块

核心库是多版本 JAR，同一个依赖在各 JDK 上提供相同的公开 API。Java 9 起自动使用新版数组访问、比较和解析实现，Java 18 起使用新版 64 位乘除法实现。只有使用 `MemorySegment` 时才需要引入 Java 22 的 `umath-ffm` 模块。

<!-- x-release-please-start-version -->
| Gradle 依赖 | 最低版本 | JPMS 模块 |
| --- | --- | --- |
| `implementation("dev.gateguardian:umath:0.1.0")` | Java 8 | `dev.gateguardian.umath` |
| `implementation("dev.gateguardian:umath-ffm:0.1.0")` | Java 22 | `dev.gateguardian.umath.ffm` |
| `annotationProcessor("dev.gateguardian:umath-lint:0.1.0")` | javac 17 | `dev.gateguardian.umath.lint` |
<!-- x-release-please-end -->

### 读写外部内存

`umath-ffm` 传递引入核心库。模块化项目只需声明 `requires dev.gateguardian.umath.ffm;`。偏移量按字节计算，支持非对齐地址。

```java
import dev.gateguardian.umath.U128;
import dev.gateguardian.umath.ffm.UnsignedMemory;
import java.lang.foreign.MemorySegment;

class Packet {
    static U128 roundTrip(U128 value) {
        MemorySegment segment = MemorySegment.ofArray(new byte[17]);
        UnsignedMemory.writeU128BE(segment, 1, value);
        return UnsignedMemory.readU128BE(segment, 1);
    }
}
```

### 启用编译期检查

将 `umath-lint` 加入 Gradle 的 `annotationProcessor` 或 javac 的 `-processorpath` 后，插件自动启用。默认为 `error`，可用 `warn` 仅报告警告，或用 `off` 关闭检查。

插件能直接检查库方法返回的无符号位，例如 `UMath.parseU32("4294967295") < 0` 和 `UMath.div(UMath.parseU8("255"), 2)`。将结果存入局部变量时，请显式标注 `@Unsigned` 以保留检查。`@Unsigned byte[]` 标注的是数组元素。零扩展后的 Java 数值、比较结果、数组下标、计数和 `UMath.checked*` 的返回值仍可按有符号数使用。

```kotlin
tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-Xplugin:UMathLint warn")
}
```

用 `@SuppressWarnings("umath")` 忽略全部规则，或用 `@SuppressWarnings("umath:signed-comparison")` 指定单条规则。

| 规则 | 检查内容 |
| --- | --- |
| `umath:signed-comparison` | `<`、`<=`、`>`、`>=` |
| `umath:signed-division` | `/`、`%`、`/=`、`%=` |
| `umath:signed-right-shift` | `>>`、`>>=`，以及 `byte`、`short` 上的 `>>>`、`>>>=` |
| `umath:implicit-sign-extension` | 赋值、返回、传参或混合运算中的隐式符号扩展，允许 `b & 0xFF` 等零扩展写法 |
| `umath:signed-string-concat` | 字符串 `+`、`+=` 和 `String.valueOf` |

## 构建与多版本 JDK 验证

维护者可查阅 [AGENTS.md](AGENTS.md) 中的实现约束、算法说明和测试指引。

全仓库构建需要 JDK 22+。运行 `nix develop` 可进入 JDK 25 开发环境。使用 JDK 21 时，可单独运行 `./gradlew :umath:build :umath-lint:build`。

编译时由 Error Prone 和 NullAway 检查 Java 源码。NullAway 按 JSpecify 语义检查空值，JSpecify 注解只在编译时引入。`check` 还会执行测试、编译基准并通过 Spotless 检查 Open Java Format 格式。`build` 额外打包源码、Javadoc 和可执行的 JMH 基准 JAR。

```sh
./gradlew spotlessApply  # 格式化 Java 源码
./gradlew spotlessCheck  # 仅检查格式
./gradlew clean build
./gradlew publishToMavenLocal

# 指定 JDK 运行满足版本要求的测试，其余模块使用构建 JDK
./gradlew check -PtestJavaHome="$JDK8_HOME"
./gradlew check -PtestJavaHome="$JDK17_HOME"
./gradlew check -PtestJavaHome="$JDK21_HOME"
```

## JMH 基准

基准位于 `umath/src/jmh/java`。默认预热 2 轮、测量 3 轮，每轮 250 毫秒，使用 1 个独立 JVM 并启用 GC 分析。结果写入 `umath/build/results/jmh/results.txt`。

```sh
# 运行全部基准
./gradlew :umath:jmh

# 用正则表达式筛选基准
./gradlew :umath:jmh -PjmhInclude='U128Benchmark.u128(DecimalLength|Write.*|ParseDecimal)'

# 直接向 JMH 传入自定义参数
./gradlew :umath:jmhJar
java -jar umath/build/libs/*-jmh.jar \
  'U128Benchmark.u128(DecimalLength|Write.*|ParseDecimal)' -wi 4 -i 5 -f 2 -w 300ms -r 300ms -prof gc
```

`gc.alloc.rate.norm` 显示每次操作分配的字节数。`u128WriteAsciiExact` 使用刚好容纳结果的缓冲区。`bigIntMul` 将乘积截取到低 128 位，与 `U128.wrappingMul` 的语义一致。

## 许可证

[Apache License, Version 2.0](LICENSE)
