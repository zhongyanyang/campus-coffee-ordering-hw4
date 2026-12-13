package edu.cqu.coffee.biz.order;

import jakarta.validation.constraints.*;
import java.util.List;

public final class Models {
    private Models() {}
    public record Recipe(String id, String name, String englishName, String description, int basePrice,
                         boolean available, boolean icedAllowed, int version, int monthlySales, String color) {}
    public record Option(String id, String category, String label, String description, int price) {}
    public record Menu(List<Recipe> recipes, List<Option> options) {}
    public record Draft(@NotBlank String recipeId, @NotBlank String size, @NotBlank String sweetness,
                        @NotBlank String temperature, @NotNull @Size(max=2) List<@NotBlank String> extras,
                        @Min(1) @Max(5) int quantity) {}
    public record Snapshot(String recipeId, String recipeName, int recipeVersion, String size, String sizeLabel,
                           String sweetness, String temperature, List<Option> extras, int basePrice, int sizePrice,
                           int unitPrice, int quantity) {}
    public record PayRequest(@NotBlank @Pattern(regexp="[0-9]{18}", message="请输入18位微信付款码") String authCode) {}
    public record OrderView(String orderNo, Snapshot item, int totalFee, Order.State state, String message,
                            long createdAt, long expiresAt, String pickup, int progress, int remainingSeconds,
                            String stage, boolean canPay, boolean canCancel, boolean paymentConfigured,
                            boolean demoPayment) {}
    public record ErrorBody(String code, String message) {}
}
