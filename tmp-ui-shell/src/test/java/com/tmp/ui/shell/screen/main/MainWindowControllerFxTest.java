package com.tmp.ui.shell.screen.main;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tmp.security.api.Login;
import com.tmp.security.api.SessionId;
import com.tmp.security.api.SessionSummary;
import com.tmp.security.api.UserId;
import com.tmp.ui.shell.JavaFxTestSupport;
import com.tmp.ui.shell.navigation.NavigationServices;
import com.tmp.ui.shell.navigation.ScreenRegistration;
import com.tmp.ui.shell.navigation.ShellNavEntry;
import com.tmp.ui.shell.theme.TmpTheme;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MainWindowControllerFxTest {

    @BeforeAll
    static void initJavaFx() {
        JavaFxTestSupport.ensureToolkit();
    }

    @Test
    void logoutButtonInvokesViewModelLogout() throws Exception {
        AtomicBoolean loggedOut = new AtomicBoolean();
        MainWindowViewModel viewModel = new MainWindowViewModel(
                new MainWindowViewModelTestSupport.EmptyCatalogue(),
                new MainWindowViewModelTestSupport.AllowAllAuthz(),
                new MainWindowViewModelTestSupport.RecordingAuthn(loggedOut),
                NavigationServices.createDefault());

        JavaFxTestSupport.runOnFxThread(() -> {
            Parent root = loadMainWindow(viewModel);
            Button logout = (Button) root.lookup("#logoutButton");
            logout.fire();
        });

        assertTrue(loggedOut.get());
    }

    @Test
    void fxmlContainsModernShellStructureWithoutLegacyStatusBar() throws Exception {
        AtomicReference<Parent> rootRef = new AtomicReference<>();

        JavaFxTestSupport.runOnFxThread(() -> {
            MainWindowViewModel viewModel = createViewModelWithSession("admin");
            rootRef.set(loadMainWindow(viewModel));
        });

        Parent root = rootRef.get();
        assertNotNull(root.lookup("#navigationList"));
        assertNotNull(root.lookup("#contentArea"));
        assertNotNull(root.lookup("#logoutButton"));
        assertNotNull(root.lookup("#userLoginLabel"));
        assertNotNull(root.lookup("#userAvatarLabel"));
        assertNull(root.lookup("#statusLabel"));
        assertNotNull(root.lookup(".main-window-top"));
        assertNotNull(root.lookup(".main-window-sidebar"));
        assertNotNull(root.lookup(".main-window-nav-section-title"));
    }

    @Test
    void currentUserLoginAndInitialAreBoundFromViewModel() throws Exception {
        AtomicReference<String> loginText = new AtomicReference<>();
        AtomicReference<String> avatarText = new AtomicReference<>();

        JavaFxTestSupport.runOnFxThread(() -> {
            MainWindowViewModel viewModel = createViewModelWithSession("admin");
            Parent root = loadMainWindow(viewModel);
            loginText.set(((Label) root.lookup("#userLoginLabel")).getText());
            avatarText.set(((Label) root.lookup("#userAvatarLabel")).getText());
        });

        assertEquals("admin", loginText.get());
        assertEquals("A", avatarText.get());
    }

    @Test
    void navigationSelectionLoadsContentIntoContentArea() throws Exception {
        AtomicReference<Integer> childCount = new AtomicReference<>();

        JavaFxTestSupport.runOnFxThread(() -> {
            MainWindowViewModel viewModel = createViewModelWithNavEntry();
            Parent root = loadMainWindow(viewModel);
            ListView<?> navigationList = (ListView<?>) root.lookup("#navigationList");
            navigationList.getSelectionModel().select(0);
            StackPane contentArea = (StackPane) root.lookup("#contentArea");
            childCount.set(contentArea.getChildren().size());
        });

        assertEquals(1, childCount.get());
    }

    @Test
    void sameUserLogoutLoginReselectLoadsContentIntoNewMainWindow() throws Exception {
        AtomicReference<Integer> afterReloginChildCount = new AtomicReference<>();
        AtomicReference<Boolean> priorContentClearedOnLogout = new AtomicReference<>();

        JavaFxTestSupport.runOnFxThread(() -> {
            MainWindowViewModel viewModel = createViewModelWithNavEntry();
            Parent firstRoot = loadMainWindow(viewModel);
            ListView<?> firstNav = (ListView<?>) firstRoot.lookup("#navigationList");
            firstNav.getSelectionModel().select(0);
            assertEquals(1, ((StackPane) firstRoot.lookup("#contentArea")).getChildren().size());

            viewModel.logout();
            priorContentClearedOnLogout.set(viewModel.contentProperty().get() == null
                    && viewModel.selectedNavigationProperty().get() == null);

            Parent secondRoot = loadMainWindow(viewModel);
            StackPane secondContent = (StackPane) secondRoot.lookup("#contentArea");
            assertEquals(0, secondContent.getChildren().size());
            ListView<?> secondNav = (ListView<?>) secondRoot.lookup("#navigationList");
            secondNav.getSelectionModel().select(0);
            afterReloginChildCount.set(secondContent.getChildren().size());
        });

        assertTrue(priorContentClearedOnLogout.get());
        assertEquals(1, afterReloginChildCount.get());
    }

    @Test
    void userSwitchLogoutLoginReselectLoadsFreshContentWithoutStaleParent() throws Exception {
        AtomicReference<Parent> firstContent = new AtomicReference<>();
        AtomicReference<Parent> thirdContent = new AtomicReference<>();
        AtomicReference<Integer> thirdChildCount = new AtomicReference<>();

        JavaFxTestSupport.runOnFxThread(() -> {
            MainWindowViewModelTestSupport.StatefulSessionAuthn authn =
                    new MainWindowViewModelTestSupport.StatefulSessionAuthn();
            authn.setSession(sessionFor("pilot_storekeeper"));
            MainWindowViewModel viewModel = createViewModelWithNavEntry(authn);

            Parent firstRoot = loadMainWindow(viewModel);
            ((ListView<?>) firstRoot.lookup("#navigationList")).getSelectionModel().select(0);
            firstContent.set(viewModel.contentProperty().get());
            assertNotNull(firstContent.get());

            viewModel.logout();
            authn.setSession(sessionFor("pilot_master"));
            Parent secondRoot = loadMainWindow(viewModel);
            ((ListView<?>) secondRoot.lookup("#navigationList")).getSelectionModel().select(0);
            viewModel.logout();

            authn.setSession(sessionFor("pilot_storekeeper"));
            Parent thirdRoot = loadMainWindow(viewModel);
            StackPane thirdArea = (StackPane) thirdRoot.lookup("#contentArea");
            ((ListView<?>) thirdRoot.lookup("#navigationList")).getSelectionModel().select(0);
            thirdContent.set(viewModel.contentProperty().get());
            thirdChildCount.set(thirdArea.getChildren().size());
        });

        assertNotNull(thirdContent.get());
        assertTrue(firstContent.get() != thirdContent.get());
        assertEquals(1, thirdChildCount.get());
    }

    @Test
    void reselectingAlreadySelectedNavigationReloadsContentArea() throws Exception {
        AtomicReference<Integer> childCount = new AtomicReference<>();

        JavaFxTestSupport.runOnFxThread(() -> {
            MainWindowViewModel viewModel = createViewModelWithNavEntry();
            Parent root = loadMainWindow(viewModel);
            @SuppressWarnings("unchecked")
            ListView<NavigationItem> navigationList = (ListView<NavigationItem>) root.lookup("#navigationList");
            navigationList.getSelectionModel().select(0);
            // Simulate stale singleton selection surviving into a new MainWindow without logout clear
            // by selecting again after content was cleared while selection id remains.
            Parent stale = viewModel.contentProperty().get();
            assertNotNull(stale);
            viewModel.contentProperty().set(null);
            ((StackPane) root.lookup("#contentArea")).getChildren().clear();
            navigationList.getSelectionModel().clearSelection();
            navigationList.getSelectionModel().select(0);
            childCount.set(((StackPane) root.lookup("#contentArea")).getChildren().size());
        });

        assertEquals(1, childCount.get());
    }

    @Test
    void layoutAtRepresentativeSizesDoesNotThrow() throws Exception {
        layoutAtSize(1024, 700);
        layoutAtSize(1600, 900);
    }

    @Test
    void disabledHistoryArrowsRemainReadableIconButtons() throws Exception {
        AtomicReference<Double> backOpacity = new AtomicReference<>();
        AtomicReference<Double> forwardOpacity = new AtomicReference<>();
        AtomicReference<Color> backFill = new AtomicReference<>();
        AtomicReference<Color> forwardFill = new AtomicReference<>();

        JavaFxTestSupport.runOnFxThread(() -> {
            MainWindowViewModel viewModel = createViewModelWithSession("admin");
            Parent root = loadMainWindow(viewModel);
            Button back = (Button) root.lookup("#historyBackButton");
            Button forward = (Button) root.lookup("#historyForwardButton");
            assertTrue(back.isDisabled());
            assertTrue(forward.isDisabled());
            backOpacity.set(back.getOpacity());
            forwardOpacity.set(forward.getOpacity());
            backFill.set(((SVGPath) back.getGraphic()).getFill() instanceof Color c ? c : null);
            forwardFill.set(((SVGPath) forward.getGraphic()).getFill() instanceof Color c ? c : null);
        });

        assertEquals(1.0, backOpacity.get(), 0.001);
        assertEquals(1.0, forwardOpacity.get(), 0.001);
        assertNotNull(backFill.get());
        assertNotNull(forwardFill.get());
        assertTrue(backFill.get().getOpacity() > 0.5);
        assertTrue(forwardFill.get().getOpacity() > 0.5);
    }

    @Test
    void mainWindowShowsUserAndRenderedNavigationAfterSessionAppears() throws Exception {
        AtomicReference<String> loginText = new AtomicReference<>();
        AtomicReference<String> avatarText = new AtomicReference<>();
        AtomicReference<Integer> itemCount = new AtomicReference<>();
        AtomicReference<Boolean> cellHasGraphic = new AtomicReference<>();

        JavaFxTestSupport.runOnFxThread(() -> {
            MainWindowViewModelTestSupport.StatefulSessionAuthn authn =
                    new MainWindowViewModelTestSupport.StatefulSessionAuthn();
            MainWindowViewModelTestSupport.MultiEntryCatalogue catalogue =
                    new MainWindowViewModelTestSupport.MultiEntryCatalogue(List.of(
                            ShellNavEntry.of(
                                    ShellNavigationIcons.NAV_USERS, "Users", "security.view.users", 1, List.of()),
                            ShellNavEntry.of(
                                    ShellNavigationIcons.NAV_ROLES, "Roles", "security.view.roles", 2, List.of())));

            MainWindowViewModel viewModel = new MainWindowViewModel(
                    catalogue,
                    new MainWindowViewModelTestSupport.AllowAllAuthz(),
                    authn,
                    NavigationServices.createDefault());
            assertEquals("—", viewModel.currentUserLoginProperty().get());

            authn.setSession(sessionFor("admin"));
            Parent root = loadMainWindow(viewModel);
            loginText.set(((Label) root.lookup("#userLoginLabel")).getText());
            avatarText.set(((Label) root.lookup("#userAvatarLabel")).getText());

            @SuppressWarnings("unchecked")
            ListView<NavigationItem> navigationList = (ListView<NavigationItem>) root.lookup("#navigationList");
            itemCount.set(navigationList.getItems().size());
            navigationList.setPrefHeight(navigationList.getItems().size() * 42 + 20);
            navigationList.applyCss();
            navigationList.layout();
            cellHasGraphic.set(firstVisibleCellHasGraphic(navigationList));
        });

        assertEquals("admin", loginText.get());
        assertEquals("A", avatarText.get());
        assertEquals(2, itemCount.get());
        assertTrue(cellHasGraphic.get());
    }

    private static boolean firstVisibleCellHasGraphic(ListView<NavigationItem> navigationList) {
        if (navigationList.getItems().isEmpty()) {
            return false;
        }
        NavigationListCell probe = new NavigationListCell();
        probe.updateItem(navigationList.getItems().get(0), false);
        javafx.scene.layout.StackPane holder = new javafx.scene.layout.StackPane(probe);
        new Scene(holder, 320, 48);
        probe.applyCss();
        probe.layout();
        return probe.getGraphic() != null;
    }

    private static SessionSummary sessionFor(String login) {
        return new SessionSummary(
                SessionId.of(UUID.randomUUID()),
                UserId.of(UUID.randomUUID()),
                Login.of(login),
                Instant.parse("2026-07-23T04:00:00Z"));
    }

    private static void layoutAtSize(double width, double height) throws Exception {
        AtomicReference<Double> contentWidth = new AtomicReference<>();
        AtomicReference<Double> contentHeight = new AtomicReference<>();

        JavaFxTestSupport.runOnFxThread(() -> {
            MainWindowViewModel viewModel = createViewModelWithSession("admin");
            Parent root = loadMainWindowRoot(viewModel);
            Stage stage = new Stage();
            Scene scene = new Scene(root, width, height);
            TmpTheme.apply(scene);
            TmpTheme.addStylesheet(scene, "com/tmp/ui/shell/screen/main/MainWindow.css");
            stage.setScene(scene);
            root.applyCss();
            root.layout();

            StackPane contentArea = (StackPane) root.lookup("#contentArea");
            assertTrue(root.lookup(".main-window-top").isVisible());
            assertTrue(((Button) root.lookup("#logoutButton")).isVisible());
            assertTrue(contentArea.getWidth() > 0);
            assertTrue(contentArea.getHeight() > 0);
            contentWidth.set(contentArea.getWidth());
            contentHeight.set(contentArea.getHeight());
            stage.close();
        });

        assertTrue(contentWidth.get() > 0);
        assertTrue(contentHeight.get() > 0);
    }

    private static MainWindowViewModel createViewModelWithSession(String login) {
        SessionSummary session = new SessionSummary(
                SessionId.of(UUID.randomUUID()),
                UserId.of(UUID.randomUUID()),
                Login.of(login),
                Instant.parse("2026-07-23T04:00:00Z"));
        return new MainWindowViewModel(
                new MainWindowViewModelTestSupport.EmptyCatalogue(),
                new MainWindowViewModelTestSupport.AllowAllAuthz(),
                new MainWindowViewModelTestSupport.SessionAuthn(session),
                NavigationServices.createDefault());
    }

    private static MainWindowViewModel createViewModelWithNavEntry() {
        return createViewModelWithNavEntry(
                new MainWindowViewModelTestSupport.SessionAuthn(sessionFor("admin")));
    }

    private static MainWindowViewModel createViewModelWithNavEntry(
            com.tmp.security.api.AuthenticationService authenticationService) {
        MainWindowViewModelTestSupport.SingleEntryCatalogue catalogue =
                new MainWindowViewModelTestSupport.SingleEntryCatalogue(
                        ShellNavEntry.of("nav.test", "Test", "view.test", 1, List.of()));
        var navigation = NavigationServices.createDefault();
        navigation.register(new ScreenRegistration(
                "view.test",
                "fxml/fixture-screen.fxml",
                () -> new com.tmp.ui.shell.navigation.FixtureViewModel("loaded")));
        return new MainWindowViewModel(
                catalogue,
                new MainWindowViewModelTestSupport.AllowAllAuthz(),
                authenticationService,
                navigation);
    }

    private static Parent loadMainWindow(MainWindowViewModel viewModel) {
        Parent root = loadMainWindowRoot(viewModel);
        Scene scene = new Scene(root, 1280, 800);
        TmpTheme.apply(scene);
        TmpTheme.addStylesheet(scene, "com/tmp/ui/shell/screen/main/MainWindow.css");
        root.applyCss();
        root.layout();
        return root;
    }

    private static Parent loadMainWindowRoot(MainWindowViewModel viewModel) {
        var navigation = NavigationServices.createDefault();
        navigation.register(new ScreenRegistration(
                "main",
                "com/tmp/ui/shell/screen/main/MainWindow.fxml",
                () -> viewModel));
        return navigation.load("main");
    }
}
