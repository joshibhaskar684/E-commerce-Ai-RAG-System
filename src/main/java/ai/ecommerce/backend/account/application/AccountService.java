package ai.ecommerce.backend.account.application;

import ai.ecommerce.backend.account.domain.Seller;
import ai.ecommerce.backend.account.domain.SellerRepository;
import ai.ecommerce.backend.account.domain.Shop;
import ai.ecommerce.backend.account.domain.ShopRepository;
import ai.ecommerce.backend.account.domain.UserAccountRepository;
import ai.ecommerce.backend.shared.domain.CurrentUser;
import ai.ecommerce.backend.shared.domain.NotFoundException;
import ai.ecommerce.backend.shared.domain.Status;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Live user, seller and shop data. Each method only returns what the signed-in user is allowed to see. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountService {

    private static final List<Status> REVIEW_STATUSES =
            List.of(Status.APPROVED, Status.PENDING, Status.REJECTED, Status.SUSPENDED, Status.INACTIVE);

    private final UserAccountRepository users;
    private final SellerRepository sellers;
    private final ShopRepository shops;

    public AccountView.SellerApplication sellerApplication(CurrentUser user) {
        return sellers.findFirstByUserIdOrderByCreatedAtDesc(user.requireUserId())
                .map(AccountView.SellerApplication::of)
                .orElseThrow(() -> new NotFoundException("This user has not applied to become a seller."));
    }

    public List<AccountView.ShopInfo> shopsOf(CurrentUser user) {
        return shops.findBySellerId(user.requireSellerId()).stream().map(AccountView.ShopInfo::of).toList();
    }

    public AccountView.Counts counts(CurrentUser user) {
        user.requireAdmin();
        return new AccountView.Counts(
                count(List.of("USER", "SELLER", "ADMIN"), users::countByRole),
                count(REVIEW_STATUSES, sellers::countByStatus),
                count(REVIEW_STATUSES, shops::countByStatus));
    }

    public AccountView.PendingApprovals pendingApprovals(CurrentUser user) {
        user.requireAdmin();
        return new AccountView.PendingApprovals(
                sellers.findTop10ByStatusOrderByCreatedAt(Status.PENDING).stream().map(Seller::getBusinessName).toList(),
                shops.findTop10ByStatusOrderByCreatedAt(Status.PENDING).stream().map(Shop::getShopName).toList());
    }

    private static <T> Map<String, Long> count(List<T> keys, Function<T, Long> counter) {
        return keys.stream().collect(Collectors.toMap(Object::toString, counter));
    }
}
