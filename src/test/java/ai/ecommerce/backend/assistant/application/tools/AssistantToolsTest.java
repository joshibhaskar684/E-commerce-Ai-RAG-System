package ai.ecommerce.backend.assistant.application.tools;

import ai.ecommerce.backend.shared.domain.CurrentUser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Authorization: the model only gets the tools that fit the user's role. */
class AssistantToolsTest {

    private static final String[] CUSTOMER_TOOLS = {"myRecentOrders", "myOrder", "myCart", "mySellerApplication"};
    private static final String[] SELLER_TOOLS = {"customerOrders", "mySales", "myLowStock", "myShops"};
    private static final String[] ADMIN_TOOLS = {"storeTotals", "pendingApprovals", "anyOrder"};

    private final AssistantTools tools = new AssistantTools(null, null, null, null);

    @Test
    void guestGetsNoTools() {
        assertThat(tools.availableTo(CurrentUser.guest())).isEmpty();
    }

    @Test
    void customerGetsOnlyCustomerTools() {
        assertThat(names(new CurrentUser(1L, null, Set.of("USER")))).containsExactlyInAnyOrder(CUSTOMER_TOOLS);
    }

    @Test
    void sellerAlsoGetsSellerTools() {
        assertThat(names(new CurrentUser(2L, 50L, Set.of("SELLER"))))
                .contains(CUSTOMER_TOOLS).contains(SELLER_TOOLS).doesNotContain(ADMIN_TOOLS);
    }

    @Test
    void aSellerIdWithoutTheSellerRoleIsNotEnough() {
        assertThat(names(new CurrentUser(1L, 50L, Set.of("USER")))).containsExactlyInAnyOrder(CUSTOMER_TOOLS);
    }

    @Test
    void adminGetsAdminTools() {
        assertThat(names(new CurrentUser(null, null, Set.of("ADMIN")))).containsExactlyInAnyOrder(ADMIN_TOOLS);
    }

    private List<String> names(CurrentUser user) {
        return tools.availableTo(user).stream().map(tool -> tool.getToolDefinition().name()).toList();
    }
}
