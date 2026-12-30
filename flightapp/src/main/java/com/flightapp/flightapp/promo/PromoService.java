package com.flightapp.flightapp.promo;

import com.flightapp.flightapp.common.BusinessRuleException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PromoService {
    private final PromoCodeRepository promoCodeRepository;

    public List<PromoCode> listActive() {
        return promoCodeRepository.findByActiveTrueOrderByExpiresAtAsc().stream()
            .filter(p -> p.getExpiresAt().isAfter(Instant.now()) && p.getUsedCount() < p.getMaxUses())
            .toList();
    }

    public BigDecimal evaluateDiscount(String code, BigDecimal subtotal, String cardBin, boolean consume) {
        if (code == null || code.isBlank()) return BigDecimal.ZERO;
        PromoCode p = promoCodeRepository.findByCodeIgnoreCase(code.trim())
            .orElseThrow(() -> new BusinessRuleException("INVALID_PROMO", "Promo code not found: " + code));
        if (!p.isActive() || p.getExpiresAt().isBefore(Instant.now())) {
            throw new BusinessRuleException("PROMO_EXPIRED", "This promo code has expired.");
        }
        if (p.getUsedCount() >= p.getMaxUses()) {
            throw new BusinessRuleException("PROMO_EXHAUSTED", "Promo code usage limit reached.");
        }
        if (subtotal.compareTo(p.getMinOrderAmount()) < 0) {
            throw new BusinessRuleException("PROMO_MIN_ORDER", "Minimum order ₹" + p.getMinOrderAmount() + " required for " + p.getCode());
        }
        if (p.getBankBinPrefix() != null && !p.getBankBinPrefix().isBlank()) {
            if (cardBin == null || !cardBin.startsWith(p.getBankBinPrefix())) {
                throw new BusinessRuleException("BIN_MISMATCH", p.getCode() + " requires a test card starting with " + p.getBankBinPrefix() + ".");
            }
        }
        BigDecimal discount = "PERCENT".equalsIgnoreCase(p.getDiscountType())
            ? subtotal.multiply(p.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
            : p.getDiscountValue();
        if (p.getMaxDiscount() != null && discount.compareTo(p.getMaxDiscount()) > 0) {
            discount = p.getMaxDiscount();
        }
        if (consume) {
            p.setUsedCount(p.getUsedCount() + 1);
            promoCodeRepository.save(p);
        }
        return discount.min(subtotal);
    }
}
