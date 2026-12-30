// SPDX-License-Identifier: Apache-2.0

import org.jspecify.annotations.NullMarked;

@NullMarked
module dev.gateguardian.umath.ffm {
    requires transitive dev.gateguardian.umath;
    requires static org.jspecify;

    exports dev.gateguardian.umath.ffm;
}
