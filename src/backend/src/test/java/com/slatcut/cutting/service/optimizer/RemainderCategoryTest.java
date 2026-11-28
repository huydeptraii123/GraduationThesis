package com.slatcut.cutting.service.optimizer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Hai mép của vùng cấm 30cm–3m: 299mm còn được bỏ, 3001mm còn được nhập kho, giữa hai mép là lỗi. */
class RemainderCategoryTest {

    @Test
    void classify_belowThirtyCentimetres_isDiscarded() {
        assertThat(RemainderCategory.classify(0)).isEqualTo(RemainderCategory.DISCARDED);
        assertThat(RemainderCategory.classify(299)).isEqualTo(RemainderCategory.DISCARDED);
    }

    @Test
    void classify_aboveThreeMetres_isRestock() {
        assertThat(RemainderCategory.classify(3001)).isEqualTo(RemainderCategory.RESTOCK);
    }

    @ParameterizedTest
    @ValueSource(ints = {300, 1500, 3000})
    void classify_insideTheForbiddenZone_throws(int remainderMm) {
        assertThatThrownBy(() -> RemainderCategory.classify(remainderMm))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(remainderMm + "mm");
    }
}
