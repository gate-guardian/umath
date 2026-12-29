// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath.bench;

import dev.gateguardian.umath.U128;
import dev.gateguardian.umath.U64;
import java.math.BigInteger;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@State(Scope.Thread)
public class U128Benchmark {
    private static final BigInteger MASK_128 = BigInteger.ONE.shiftLeft(128).subtract(BigInteger.ONE);

    private U128 value;
    private U128 operand;
    private U64 divisor64;
    private BigInteger bigValue;
    private BigInteger bigOperand;
    private BigInteger bigDivisor64;
    private String decimal;
    private byte[] asciiBuffer;
    private byte[] exactBuffer;

    @Setup
    public void setup() {
        value = U128.fromBits(0x1234_5678_9ABC_DEF0L, 0xFEDC_BA98_7654_3211L);
        operand = U128.fromBits(0x0000_0000_0123_4567L, 0x89AB_CDEF_0123_4567L);
        divisor64 = U64.parse("10000000000000000000");
        bigValue = new BigInteger(value.toFixedHex(), 16);
        bigOperand = new BigInteger(operand.toFixedHex(), 16);
        bigDivisor64 = new BigInteger(divisor64.toFixedHex(), 16);
        decimal = value.toString();
        asciiBuffer = new byte[48];
        exactBuffer = new byte[decimal.length()];
    }

    @Benchmark
    public U128 u128Mul() {
        return value.wrappingMul(operand);
    }

    @Benchmark
    public BigInteger bigIntMul() {
        return bigValue.multiply(bigOperand).and(MASK_128);
    }

    @Benchmark
    public U128 u128Div64() {
        return value.div(divisor64);
    }

    @Benchmark
    public BigInteger bigIntDiv64() {
        return bigValue.divide(bigDivisor64);
    }

    @Benchmark
    public U128 u128Div128() {
        return value.div(operand);
    }

    @Benchmark
    public BigInteger bigIntDiv128() {
        return bigValue.divide(bigOperand);
    }

    @Benchmark
    public String u128ToDecimal() {
        return value.toString();
    }

    @Benchmark
    public int u128WriteAscii() {
        return value.writeAscii(asciiBuffer, 0);
    }

    @Benchmark
    public int u128DecimalLength() {
        return value.decimalLength();
    }

    @Benchmark
    public int u128WriteAsciiExact() {
        return value.writeAscii(exactBuffer, 0);
    }

    @Benchmark
    public int u128WriteFixedHexAscii() {
        return value.writeFixedHexAscii(asciiBuffer, 0);
    }

    @Benchmark
    public U128 u128ParseDecimal() {
        return U128.parse(decimal);
    }

    @Benchmark
    public String bigIntToDecimal() {
        return bigValue.toString();
    }
}
