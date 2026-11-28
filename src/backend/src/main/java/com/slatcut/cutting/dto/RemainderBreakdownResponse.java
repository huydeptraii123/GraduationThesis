package com.slatcut.cutting.dto;

import com.slatcut.cutting.domain.RemainderType;
import java.math.BigDecimal;

/** Tổng độ dài phần dư theo 1 trong 2 loại (bỏ &lt;30cm / nhập lại kho &gt;3m); 30cm–3m là vùng cấm, không có loại riêng. */
public record RemainderBreakdownResponse(RemainderType remainderType, BigDecimal totalM) {
}
