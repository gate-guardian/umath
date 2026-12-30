// SPDX-License-Identifier: Apache-2.0

package dev.gateguardian.umath;

import java.util.Arrays;
import java.util.NoSuchElementException;
import org.jspecify.annotations.Nullable;

/**
 * Unsigned comparison, extrema, sorting, and binary search over primitive arrays.
 *
 * <p>Whole-array comparison orders {@code null} before every array. Range operations use
 * an inclusive start and an exclusive end. Both {@code min} and {@code max} throw
 * {@link NoSuchElementException} for an empty range.
 *
 * <p>Binary search requires ascending unsigned order, as produced by {@code sort}. The return
 * value is an absolute array index of a matching element, or {@code -(insertionPoint + 1)}
 * if absent. Any matching index may be returned for duplicate values.
 */
public final class UArrays {
    private UArrays() {}

    static void checkRange(int length, int fromIndex, int toIndex) {
        if (fromIndex > toIndex) {
            throw new IllegalArgumentException("fromIndex(" + fromIndex + ") > toIndex(" + toIndex + ")");
        }
        if (fromIndex < 0) {
            throw new ArrayIndexOutOfBoundsException(fromIndex);
        }
        if (toIndex > length) {
            throw new ArrayIndexOutOfBoundsException(toIndex);
        }
    }

    private static void checkNonEmptyRange(int length, int fromIndex, int toIndex) {
        checkRange(length, fromIndex, toIndex);
        if (fromIndex == toIndex) {
            throw new NoSuchElementException("Empty range [" + fromIndex + ", " + toIndex + ")");
        }
    }

    /** Compares two {@code byte} arrays lexicographically, treating elements as unsigned. */
    public static int compare(@Unsigned byte @Nullable [] a, @Unsigned byte @Nullable [] b) {
        return UIntrinsics.compareUnsigned(a, b);
    }

    /** Compares two {@code byte} array slices lexicographically, treating elements as unsigned. */
    public static int compare(
            @Unsigned byte[] a, int aFromIndex, int aToIndex, @Unsigned byte[] b, int bFromIndex, int bToIndex) {
        return UIntrinsics.compareUnsigned(a, aFromIndex, aToIndex, b, bFromIndex, bToIndex);
    }

    /** Compares two {@code short} arrays lexicographically, treating elements as unsigned. */
    public static int compare(@Unsigned short @Nullable [] a, @Unsigned short @Nullable [] b) {
        return UIntrinsics.compareUnsigned(a, b);
    }

    /** Compares two {@code short} array slices lexicographically, treating elements as unsigned. */
    public static int compare(
            @Unsigned short[] a, int aFromIndex, int aToIndex, @Unsigned short[] b, int bFromIndex, int bToIndex) {
        return UIntrinsics.compareUnsigned(a, aFromIndex, aToIndex, b, bFromIndex, bToIndex);
    }

    /** Compares two {@code int} arrays lexicographically, treating elements as unsigned. */
    public static int compare(@Unsigned int @Nullable [] a, @Unsigned int @Nullable [] b) {
        return UIntrinsics.compareUnsigned(a, b);
    }

    /** Compares two {@code int} array slices lexicographically, treating elements as unsigned. */
    public static int compare(
            @Unsigned int[] a, int aFromIndex, int aToIndex, @Unsigned int[] b, int bFromIndex, int bToIndex) {
        return UIntrinsics.compareUnsigned(a, aFromIndex, aToIndex, b, bFromIndex, bToIndex);
    }

    /** Compares two {@code long} arrays lexicographically, treating elements as unsigned. */
    public static int compare(@Unsigned long @Nullable [] a, @Unsigned long @Nullable [] b) {
        return UIntrinsics.compareUnsigned(a, b);
    }

    /** Compares two {@code long} array slices lexicographically, treating elements as unsigned. */
    public static int compare(
            @Unsigned long[] a, int aFromIndex, int aToIndex, @Unsigned long[] b, int bFromIndex, int bToIndex) {
        return UIntrinsics.compareUnsigned(a, aFromIndex, aToIndex, b, bFromIndex, bToIndex);
    }

    /** Returns the unsigned minimum element of {@code array}. */
    public static @Unsigned byte min(@Unsigned byte[] array) {
        return min(array, 0, array.length);
    }

    /** Returns the unsigned minimum element in {@code array[fromIndex..toIndex)}. */
    public static @Unsigned byte min(@Unsigned byte[] array, int fromIndex, int toIndex) {
        checkNonEmptyRange(array.length, fromIndex, toIndex);
        byte best = array[fromIndex];
        for (int i = fromIndex + 1; i < toIndex; i++) {
            best = UMath.min(best, array[i]);
        }
        return best;
    }

    /** Returns the unsigned minimum element of {@code array}. */
    public static @Unsigned short min(@Unsigned short[] array) {
        return min(array, 0, array.length);
    }

    /** Returns the unsigned minimum element in {@code array[fromIndex..toIndex)}. */
    public static @Unsigned short min(@Unsigned short[] array, int fromIndex, int toIndex) {
        checkNonEmptyRange(array.length, fromIndex, toIndex);
        short best = array[fromIndex];
        for (int i = fromIndex + 1; i < toIndex; i++) {
            best = UMath.min(best, array[i]);
        }
        return best;
    }

    /** Returns the unsigned minimum element of {@code array}. */
    public static @Unsigned int min(@Unsigned int[] array) {
        return min(array, 0, array.length);
    }

    /** Returns the unsigned minimum element in {@code array[fromIndex..toIndex)}. */
    public static @Unsigned int min(@Unsigned int[] array, int fromIndex, int toIndex) {
        checkNonEmptyRange(array.length, fromIndex, toIndex);
        int best = array[fromIndex] ^ Integer.MIN_VALUE;
        for (int i = fromIndex + 1; i < toIndex; i++) {
            best = Math.min(best, array[i] ^ Integer.MIN_VALUE);
        }
        return best ^ Integer.MIN_VALUE;
    }

    /** Returns the unsigned minimum element of {@code array}. */
    public static @Unsigned long min(@Unsigned long[] array) {
        return min(array, 0, array.length);
    }

    /** Returns the unsigned minimum element in {@code array[fromIndex..toIndex)}. */
    public static @Unsigned long min(@Unsigned long[] array, int fromIndex, int toIndex) {
        checkNonEmptyRange(array.length, fromIndex, toIndex);
        long best = array[fromIndex];
        for (int i = fromIndex + 1; i < toIndex; i++) {
            best = UMath.min(best, array[i]);
        }
        return best;
    }

    /** Returns the unsigned maximum element of {@code array}. */
    public static @Unsigned byte max(@Unsigned byte[] array) {
        return max(array, 0, array.length);
    }

    /** Returns the unsigned maximum element in {@code array[fromIndex..toIndex)}. */
    public static @Unsigned byte max(@Unsigned byte[] array, int fromIndex, int toIndex) {
        checkNonEmptyRange(array.length, fromIndex, toIndex);
        byte best = array[fromIndex];
        for (int i = fromIndex + 1; i < toIndex; i++) {
            best = UMath.max(best, array[i]);
        }
        return best;
    }

    /** Returns the unsigned maximum element of {@code array}. */
    public static @Unsigned short max(@Unsigned short[] array) {
        return max(array, 0, array.length);
    }

    /** Returns the unsigned maximum element in {@code array[fromIndex..toIndex)}. */
    public static @Unsigned short max(@Unsigned short[] array, int fromIndex, int toIndex) {
        checkNonEmptyRange(array.length, fromIndex, toIndex);
        short best = array[fromIndex];
        for (int i = fromIndex + 1; i < toIndex; i++) {
            best = UMath.max(best, array[i]);
        }
        return best;
    }

    /** Returns the unsigned maximum element of {@code array}. */
    public static @Unsigned int max(@Unsigned int[] array) {
        return max(array, 0, array.length);
    }

    /** Returns the unsigned maximum element in {@code array[fromIndex..toIndex)}. */
    public static @Unsigned int max(@Unsigned int[] array, int fromIndex, int toIndex) {
        checkNonEmptyRange(array.length, fromIndex, toIndex);
        int best = array[fromIndex] ^ Integer.MIN_VALUE;
        for (int i = fromIndex + 1; i < toIndex; i++) {
            best = Math.max(best, array[i] ^ Integer.MIN_VALUE);
        }
        return best ^ Integer.MIN_VALUE;
    }

    /** Returns the unsigned maximum element of {@code array}. */
    public static @Unsigned long max(@Unsigned long[] array) {
        return max(array, 0, array.length);
    }

    /** Returns the unsigned maximum element in {@code array[fromIndex..toIndex)}. */
    public static @Unsigned long max(@Unsigned long[] array, int fromIndex, int toIndex) {
        checkNonEmptyRange(array.length, fromIndex, toIndex);
        long best = array[fromIndex];
        for (int i = fromIndex + 1; i < toIndex; i++) {
            best = UMath.max(best, array[i]);
        }
        return best;
    }

    /** Sorts {@code array} in place in ascending unsigned order. */
    public static void sort(@Unsigned byte[] array) {
        sort(array, 0, array.length);
    }

    /** Sorts {@code array[fromIndex..toIndex)} in place in ascending unsigned order. */
    public static void sort(@Unsigned byte[] array, int fromIndex, int toIndex) {
        checkRange(array.length, fromIndex, toIndex);
        int length = toIndex - fromIndex;
        if (length <= 1) {
            return;
        }
        if (length >= 64) {
            int[] counts = new int[256];
            for (int i = fromIndex; i < toIndex; i++) {
                counts[array[i] & 0xFF]++;
            }
            int pos = fromIndex;
            for (int value = 0; value < counts.length; value++) {
                int count = counts[value];
                if (count > 0) {
                    Arrays.fill(array, pos, pos + count, (byte) value);
                    pos += count;
                }
            }
            return;
        }
        for (int i = fromIndex; i < toIndex; i++) {
            array[i] ^= Byte.MIN_VALUE;
        }
        Arrays.sort(array, fromIndex, toIndex);
        for (int i = fromIndex; i < toIndex; i++) {
            array[i] ^= Byte.MIN_VALUE;
        }
    }

    /** Sorts {@code array} in place in ascending unsigned order. */
    public static void sort(@Unsigned short[] array) {
        sort(array, 0, array.length);
    }

    /** Sorts {@code array[fromIndex..toIndex)} in place in ascending unsigned order. */
    public static void sort(@Unsigned short[] array, int fromIndex, int toIndex) {
        checkRange(array.length, fromIndex, toIndex);
        int length = toIndex - fromIndex;
        if (length <= 1) {
            return;
        }
        if (length >= 2048) {
            int[] counts = new int[65_536];
            for (int i = fromIndex; i < toIndex; i++) {
                counts[array[i] & 0xFFFF]++;
            }
            int pos = fromIndex;
            for (int value = 0; value < counts.length; value++) {
                int count = counts[value];
                if (count > 0) {
                    Arrays.fill(array, pos, pos + count, (short) value);
                    pos += count;
                }
            }
            return;
        }
        for (int i = fromIndex; i < toIndex; i++) {
            array[i] ^= Short.MIN_VALUE;
        }
        Arrays.sort(array, fromIndex, toIndex);
        for (int i = fromIndex; i < toIndex; i++) {
            array[i] ^= Short.MIN_VALUE;
        }
    }

    /** Sorts {@code array} in place in ascending unsigned order. */
    public static void sort(@Unsigned int[] array) {
        sort(array, 0, array.length);
    }

    /** Sorts {@code array[fromIndex..toIndex)} in place in ascending unsigned order. */
    public static void sort(@Unsigned int[] array, int fromIndex, int toIndex) {
        checkRange(array.length, fromIndex, toIndex);
        if (toIndex - fromIndex <= 1) {
            return;
        }
        for (int i = fromIndex; i < toIndex; i++) {
            array[i] ^= Integer.MIN_VALUE;
        }
        Arrays.sort(array, fromIndex, toIndex);
        for (int i = fromIndex; i < toIndex; i++) {
            array[i] ^= Integer.MIN_VALUE;
        }
    }

    /** Sorts {@code array} in place in ascending unsigned order. */
    public static void sort(@Unsigned long[] array) {
        sort(array, 0, array.length);
    }

    /** Sorts {@code array[fromIndex..toIndex)} in place in ascending unsigned order. */
    public static void sort(@Unsigned long[] array, int fromIndex, int toIndex) {
        checkRange(array.length, fromIndex, toIndex);
        if (toIndex - fromIndex <= 1) {
            return;
        }
        for (int i = fromIndex; i < toIndex; i++) {
            array[i] ^= Long.MIN_VALUE;
        }
        Arrays.sort(array, fromIndex, toIndex);
        for (int i = fromIndex; i < toIndex; i++) {
            array[i] ^= Long.MIN_VALUE;
        }
    }

    /** Searches an unsigned-sorted array for {@code key}. */
    public static int binarySearch(@Unsigned byte[] array, @Unsigned byte key) {
        return binarySearch(array, 0, array.length, key);
    }

    /** Searches the unsigned-sorted range {@code [fromIndex, toIndex)} for {@code key}. */
    public static int binarySearch(@Unsigned byte[] array, int fromIndex, int toIndex, @Unsigned byte key) {
        checkRange(array.length, fromIndex, toIndex);
        int target = key & 0xFF;
        int low = fromIndex;
        int high = toIndex - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            int midVal = array[mid] & 0xFF;
            if (midVal < target) {
                low = mid + 1;
            } else if (midVal > target) {
                high = mid - 1;
            } else {
                return mid;
            }
        }
        return -low - 1;
    }

    /** Searches an unsigned-sorted array for {@code key}. */
    public static int binarySearch(@Unsigned short[] array, @Unsigned short key) {
        return binarySearch(array, 0, array.length, key);
    }

    /** Searches the unsigned-sorted range {@code [fromIndex, toIndex)} for {@code key}. */
    public static int binarySearch(@Unsigned short[] array, int fromIndex, int toIndex, @Unsigned short key) {
        checkRange(array.length, fromIndex, toIndex);
        int target = key & 0xFFFF;
        int low = fromIndex;
        int high = toIndex - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            int midVal = array[mid] & 0xFFFF;
            if (midVal < target) {
                low = mid + 1;
            } else if (midVal > target) {
                high = mid - 1;
            } else {
                return mid;
            }
        }
        return -low - 1;
    }

    /** Searches an unsigned-sorted array for {@code key}. */
    public static int binarySearch(@Unsigned int[] array, @Unsigned int key) {
        return binarySearch(array, 0, array.length, key);
    }

    /** Searches the unsigned-sorted range {@code [fromIndex, toIndex)} for {@code key}. */
    public static int binarySearch(@Unsigned int[] array, int fromIndex, int toIndex, @Unsigned int key) {
        checkRange(array.length, fromIndex, toIndex);
        int target = key ^ Integer.MIN_VALUE;
        int low = fromIndex;
        int high = toIndex - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            int midVal = array[mid] ^ Integer.MIN_VALUE;
            if (midVal < target) {
                low = mid + 1;
            } else if (midVal > target) {
                high = mid - 1;
            } else {
                return mid;
            }
        }
        return -low - 1;
    }

    /** Searches an unsigned-sorted array for {@code key}. */
    public static int binarySearch(@Unsigned long[] array, @Unsigned long key) {
        return binarySearch(array, 0, array.length, key);
    }

    /** Searches the unsigned-sorted range {@code [fromIndex, toIndex)} for {@code key}. */
    public static int binarySearch(@Unsigned long[] array, int fromIndex, int toIndex, @Unsigned long key) {
        checkRange(array.length, fromIndex, toIndex);
        long target = key ^ Long.MIN_VALUE;
        int low = fromIndex;
        int high = toIndex - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            long midVal = array[mid] ^ Long.MIN_VALUE;
            if (midVal < target) {
                low = mid + 1;
            } else if (midVal > target) {
                high = mid - 1;
            } else {
                return mid;
            }
        }
        return -low - 1;
    }
}
