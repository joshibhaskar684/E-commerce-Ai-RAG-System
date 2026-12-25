package ai.ecommerce.backend.account.application;

import ai.ecommerce.backend.account.domain.Seller;
import ai.ecommerce.backend.account.domain.Shop;

import java.util.List;
import java.util.Map;

/** The only account data the model ever sees. */
public final class AccountView {

    private AccountView() {
    }

    public record SellerApplication(String businessName, String status, String rejectionReason, String appliedOn) {

        static SellerApplication of(Seller seller) {
            return new SellerApplication(seller.getBusinessName(), String.valueOf(seller.getStatus()),
                    seller.getRejectionReason(), String.valueOf(seller.getCreatedAt()));
        }
    }

    public record ShopInfo(String shopName, String city, String status, String rejectionReason,
                           Double rating, Integer totalReviews) {

        static ShopInfo of(Shop shop) {
            return new ShopInfo(shop.getShopName(), shop.getCity(), String.valueOf(shop.getStatus()),
                    shop.getRejectionReason(), shop.getRating(), shop.getTotalReviews());
        }
    }

    public record Counts(Map<String, Long> usersByRole, Map<String, Long> sellersByStatus, Map<String, Long> shopsByStatus) {
    }

    /** The oldest applications still waiting for an admin. With shorter names the model often did not understand the result. */
    public record PendingApprovals(List<String> sellersWaitingForApproval, List<String> shopsWaitingForApproval) {
    }
}
