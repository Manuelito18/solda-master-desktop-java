package com.soldamaster.app;

import com.soldamaster.app.pages.ComprasPage;
import com.soldamaster.app.pages.DashboardPage;
import com.soldamaster.app.pages.EntidadesPage;
import com.soldamaster.app.pages.InventarioPage;
import com.soldamaster.app.pages.ReportesPage;
import com.soldamaster.app.pages.VentasPage;
import com.soldamaster.app.session.NavSection;
import com.soldamaster.app.session.Navigator;
import com.soldamaster.app.session.Session;
import com.soldamaster.app.ui.AppPage;
import com.soldamaster.app.ui.Icons;
import com.soldamaster.app.ui.ModalDialog;
import com.soldamaster.app.ui.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Contenedor principal: barra lateral, encabezado y cambio de páginas. */
public final class ShellView implements Navigator {
    private final AppContext context;
    private final Session session;
    private final Runnable onLogout;

    private final StackPane root = new StackPane();
    private final BorderPane frame = new BorderPane();
    private final StackPane content = new StackPane();
    private final VBox sidebar = new VBox(5);
    private final Map<NavSection, AppPage> pages = new EnumMap<>(NavSection.class);
    private final Map<NavSection, NavItem> navItems = new LinkedHashMap<>();
    private final Label headerTitle = Ui.text("Inicio", "header-title");
    private final Label headerSubtitle = Ui.text("Resumen operativo", "header-subtitle");
    private final StackPane toastHost = new StackPane();

    private NavSection current = NavSection.INICIO;

    private record NavItem(HBox node, Label label, String icon) {
    }

    public ShellView(AppContext context, Runnable onLogout) {
        this.context = context;
        this.session = context.session();
        this.onLogout = onLogout;
        context.setNavigator(this);
        context.api().setSessionExpiredHandler(() -> javafx.application.Platform.runLater(() -> {
            ModalDialog.info(ownerWindow(), "Sesión expirada",
                    "Tu sesión ya no es válida. Vuelve a iniciar sesión para continuar.");
            onLogout.run();
        }));

        frame.setLeft(buildSidebar());
        frame.setTop(buildHeader());
        frame.setCenter(content);
        content.setStyle("-fx-background-color: #F8FAFC;");

        toastHost.getChildren().add(frame);
        toastHost.setPickOnBounds(false);
        root.getChildren().add(toastHost);

        context.catalogs().load(context.catalogService(), null,
                error -> toast(errorMessage(error, "No se pudieron cargar los catálogos."), true));
        navigate(NavSection.INICIO);
    }

    public Parent root() {
        return root;
    }

    /* ------------------------------ Sidebar ------------------------------- */

    private Node buildSidebar() {
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(238);
        sidebar.setMinWidth(238);
        sidebar.setMaxWidth(238);

        Label mark = new Label("SM");
        mark.getStyleClass().add("brand-mark");
        mark.setStyle("-fx-text-fill: #FFFFFF; -fx-font-weight: 800; -fx-font-size: 15px;");
        VBox brandText = new VBox(0,
                Ui.text("Solda Master", "brand-title"),
                Ui.text("ERP · PUNTO DE VENTA", "brand-subtitle"));
        HBox brand = new HBox(11, mark, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.setPadding(new Insets(0, 0, 22, 4));

        sidebar.getChildren().addAll(brand);

        addGroup("OPERACIÓN", NavSection.INICIO, NavSection.VENTAS, NavSection.INVENTARIO);
        addGroup("GESTIÓN", NavSection.COMPRAS, NavSection.ENTIDADES);
        addGroup("ANÁLISIS", NavSection.REPORTES);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label initials = new Label(initials(session.displayName()));
        initials.setStyle("-fx-text-fill: #FCD34D; -fx-font-weight: 800; -fx-font-size: 12px;");
        StackPane avatar = new StackPane(initials);
        avatar.setStyle("-fx-background-color: #3F362E; -fx-background-radius: 99; -fx-min-width: 32; -fx-min-height: 32; -fx-max-width: 32; -fx-max-height: 32;");
        VBox who = new VBox(0,
                Ui.text(session.displayName(), "user-name"),
                Ui.text(session.roleLabel() + " · #" + session.idUsuario(), "user-role"));
        HBox user = new HBox(9, avatar, who);
        user.setAlignment(Pos.CENTER_LEFT);
        user.getStyleClass().add("user-card");
        HBox.setHgrow(user, Priority.ALWAYS);

        Button logout = Ui.iconButton("logout");
        Ui.tooltip(logout, "Cerrar sesión");
        logout.setStyle("-fx-background-color: transparent;");
        logout.setOnAction(event -> {
            if (ModalDialog.confirm(ownerWindow(), "Cerrar sesión",
                    "¿Deseas salir de la sesión actual?", "Cerrar sesión", true)) {
                onLogout.run();
            }
        });

        VBox footer = new VBox(8, user, logout);
        footer.setAlignment(Pos.CENTER);
        footer.setPadding(new Insets(12, 0, 0, 0));

        sidebar.getChildren().addAll(spacer, footer);
        return sidebar;
    }

    private void addGroup(String caption, NavSection... sections) {
        Label label = Ui.text(caption, "nav-caption");
        sidebar.getChildren().add(label);
        for (NavSection section : sections) {
            if (!session.canAccess(section)) {
                continue;
            }
            String icon = switch (section) {
                case INICIO -> "dashboard";
                case VENTAS -> "cart";
                case INVENTARIO -> "package";
                case COMPRAS -> "truck";
                case ENTIDADES -> "users";
                case REPORTES -> "report";
            };
            HBox node = navNode(section, icon);
            sidebar.getChildren().add(node);
        }
    }

    private HBox navNode(NavSection section, String icon) {
        Label label = Ui.text(section.label(), "nav-label");
        HBox item = new HBox(10, Icons.icon(icon, 17, "#A8A29E"), label);
        item.setAlignment(Pos.CENTER_LEFT);
        item.getStyleClass().add("nav-item");
        item.setMaxWidth(Double.MAX_VALUE);
        item.setOnMouseClicked(event -> navigate(section));
        navItems.put(section, new NavItem(item, label, icon));
        return item;
    }

    /* ------------------------------- Header ------------------------------- */

    private Node buildHeader() {
        VBox titles = new VBox(1, headerTitle, headerSubtitle);

        Circle dot = new Circle(4, Color.web("#15803D"));
        Label server = Ui.text(shortUrl(context.api().baseUrl()), "text-muted");
        HBox serverPill = new HBox(7, dot, server);
        serverPill.setAlignment(Pos.CENTER);
        serverPill.getStyleClass().add("server-pill");
        Ui.tooltip(serverPill, context.api().baseUrl());

        Label date = Ui.text(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEE d MMM", new Locale("es", "PE"))), "text-muted");

        Button refresh = Ui.iconButton("refresh");
        Ui.tooltip(refresh, "Actualizar catálogos y pantalla");
        refresh.setOnAction(event -> refreshAll());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox right = new HBox(14, serverPill, date, refresh);
        right.setAlignment(Pos.CENTER_RIGHT);

        HBox header = new HBox(18, titles, spacer, right);
        header.getStyleClass().add("app-header");
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private String shortUrl(String url) {
        String value = url == null ? "" : url.replace("http://", "").replace("https://", "");
        return value.length() > 34 ? value.substring(0, 31) + "…" : value;
    }

    private String initials(String name) {
        if (name == null || name.isBlank()) {
            return "SM";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].charAt(0) + "" + parts[1].charAt(0)).toUpperCase();
    }

    private void updateNav() {
        navItems.forEach((section, item) -> {
            boolean active = section == current;
            item.node().getStyleClass().remove("nav-item-active");
            if (active) {
                item.node().getStyleClass().add("nav-item-active");
            }
            item.label().getStyleClass().remove("nav-label-active");
            if (active) {
                item.label().getStyleClass().add("nav-label-active");
            }
            item.node().getChildren().set(0,
                    Icons.icon(item.icon(), 17, active ? "#FCD34D" : "#A8A29E"));
        });
    }

    /* ----------------------------- Navegación ----------------------------- */

    @Override
    public void navigate(NavSection section) {
        if (section == null || !session.canAccess(section)) {
            return;
        }
        current = section;
        AppPage page = pages.computeIfAbsent(section, this::createPage);
        content.getChildren().setAll(page.view());
        updateNav();
        headerTitle.setText(section.label());
        headerSubtitle.setText(section.subtitle());
        page.onShow();
    }

    private AppPage createPage(NavSection section) {
        return switch (section) {
            case INICIO -> new DashboardPage(context);
            case VENTAS -> new VentasPage(context);
            case INVENTARIO -> new InventarioPage(context);
            case COMPRAS -> new ComprasPage(context);
            case ENTIDADES -> new EntidadesPage(context);
            case REPORTES -> new ReportesPage(context);
        };
    }

    @Override
    public void openVenta(int idVenta) {
        navigate(NavSection.VENTAS);
        AppPage page = pages.get(NavSection.VENTAS);
        if (page instanceof VentasPage salesPage) {
            salesPage.openVenta(idVenta);
        }
    }

    @Override
    public void openPos() {
        navigate(NavSection.VENTAS);
        AppPage page = pages.get(NavSection.VENTAS);
        if (page instanceof VentasPage salesPage) {
            salesPage.openPos();
        }
    }

    @Override
    public void openOrden(int idOrden) {
        navigate(NavSection.COMPRAS);
        AppPage page = pages.get(NavSection.COMPRAS);
        if (page instanceof ComprasPage comprasPage) {
            comprasPage.openOrden(idOrden);
        }
    }

    @Override
    public void openCompra(int idCompra) {
        navigate(NavSection.COMPRAS);
        AppPage page = pages.get(NavSection.COMPRAS);
        if (page instanceof ComprasPage comprasPage) {
            comprasPage.openCompra(idCompra);
        }
    }

    @Override
    public void toast(String message, boolean error) {
        ModalDialog.toast(toastHost, message, error);
    }

    @Override
    public void refreshAll() {
        context.catalogs().reset();
        context.catalogs().load(context.catalogService(), null,
                error -> toast(errorMessage(error, "No se pudieron cargar los catálogos."), true));
        AppPage page = pages.get(current);
        if (page != null) {
            page.onShow();
        }
        toast("Información actualizada.", false);
    }

    @Override
    public Window ownerWindow() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }

    private String errorMessage(Throwable error, String fallback) {
        if (error instanceof com.soldamaster.app.api.ApiException apiError) {
            return apiError.getMessage();
        }
        return fallback;
    }
}
