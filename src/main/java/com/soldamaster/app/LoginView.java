package com.soldamaster.app;

import com.soldamaster.app.api.ApiClient;
import com.soldamaster.app.api.ApiException;
import com.soldamaster.app.api.EntityService;
import com.soldamaster.app.config.AppConfig;
import com.soldamaster.app.model.Entidades.LoginResponse;
import com.soldamaster.app.session.Session;
import com.soldamaster.app.ui.Icons;
import com.soldamaster.app.ui.Ui;
import com.soldamaster.app.util.Async;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.function.Consumer;

/** Pantalla de acceso. El backend no emite token: solo devuelve el perfil. */
public final class LoginView extends StackPane {
    private final AppConfig config;
    private final Consumer<Session> onLogin;
    private final TextField usuario = Ui.input("admin");
    private final PasswordField password = Ui.password("••••••••");
    private final TextField servidor = Ui.input(AppConfig.DEFAULT_BASE_URL);
    private final Label error = new Label();
    private final HBox errorBox = new HBox(error);
    private final Button submit = Ui.primary("Ingresar", "logout");
    private final ProgressIndicator progress = new ProgressIndicator();

    public LoginView(AppConfig config, Consumer<Session> onLogin) {
        this.config = config;
        this.onLogin = onLogin;
        servidor.setText(config.baseUrl());
        getStyleClass().add("login-root");
        setStyle("-fx-background-color: #F8FAFC;");

        HBox split = new HBox();
        split.setFillHeight(true);
        split.getChildren().addAll(brandPanel(), formPanel());
        HBox.setHgrow(formPanelHolder, Priority.ALWAYS);
        getChildren().add(split);
    }

    private final StackPane formPanelHolder = new StackPane();

    private Node brandPanel() {
        VBox panel = new VBox(26);
        panel.setPrefWidth(470);
        panel.setMinWidth(380);
        panel.setPadding(new Insets(46, 48, 44, 48));
        panel.setStyle("-fx-background-color: linear-gradient(to bottom right, #1C1917 0%, #292018 62%, #3B2A17 100%);");

        HBox brand = new HBox(12);
        brand.setAlignment(Pos.CENTER_LEFT);
        Label mark = new Label("SM");
        mark.getStyleClass().add("brand-mark");
        mark.setStyle("-fx-text-fill: #FFFFFF; -fx-font-weight: 800; -fx-font-size: 15px;");
        VBox brandText = new VBox(1, text("Solda Master", "brand-title"), text("ERP · PUNTO DE VENTA", "brand-subtitle"));
        brand.getChildren().addAll(mark, brandText);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label eyebrow = text("GESTIÓN INTEGRAL DE FERRETERÍA", "brand-subtitle");
        eyebrow.setStyle("-fx-text-fill: #D97706; -fx-font-size: 10.5px; -fx-font-weight: 800;");
        Label claim = new Label("Toda la operación\ndel negocio, en un\nsolo lugar.");
        claim.setStyle("-fx-text-fill: #FAFAF9; -fx-font-size: 35px; -fx-font-weight: 800; -fx-line-spacing: 3px;");
        Label description = new Label(
                "Vende en mostrador, controla el inventario, abastece a tu tienda y cobra los créditos sin salir del sistema.");
        description.setWrapText(true);
        description.setMaxWidth(340);
        description.setStyle("-fx-text-fill: #A8A29E; -fx-font-size: 13.5px; -fx-line-spacing: 3px;");

        VBox features = new VBox(14,
                feature("cart", "Punto de venta con IGV y comprobantes"),
                feature("package", "Stock, lotes y kardex en tiempo real"),
                feature("truck", "Órdenes de compra y abastecimiento"),
                feature("report", "Reportes de ventas, compras y utilidad")
        );

        Label footer = new Label("© 2026 Solda Master · Cliente de escritorio");
        footer.setStyle("-fx-text-fill: #57534E; -fx-font-size: 10.5px;");

        panel.getChildren().addAll(brand, spacer, eyebrow, claim, description, features, footer);
        return panel;
    }

    private Node feature(String icon, String text) {
        HBox row = new HBox(11);
        row.setAlignment(Pos.CENTER_LEFT);
        StackPane iconBox = new StackPane(Icons.icon(icon, 16, "#FCD34D"));
        iconBox.setStyle("-fx-background-color: rgba(180, 83, 9, 0.30); -fx-background-radius: 8; -fx-padding: 8;");
        Label label = new Label(text);
        label.setStyle("-fx-text-fill: #D6D3D1; -fx-font-size: 12.5px;");
        row.getChildren().addAll(iconBox, label);
        return row;
    }

    private Node formPanel() {
        VBox card = new VBox(20);
        card.setMaxWidth(420);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setPadding(new Insets(8));

        Label title = new Label("Bienvenido de nuevo");
        title.setStyle("-fx-font-size: 25px; -fx-font-weight: 800; -fx-text-fill: #0F172A;");
        Label subtitle = new Label("Ingresa con tu cuenta para continuar.");
        subtitle.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #64748B;");

        error.setWrapText(true);
        error.getStyleClass().add("text-danger");
        errorBox.getStyleClass().addAll("alert", "alert-error");
        errorBox.setVisible(false);
        errorBox.setManaged(false);

        usuario.setPrefHeight(42);
        password.setPrefHeight(42);
        servidor.setPrefHeight(38);

        progress.setPrefSize(18, 18);
        progress.setVisible(false);
        progress.setManaged(false);

        submit.setPrefHeight(43);
        submit.setMaxWidth(Double.MAX_VALUE);
        submit.setOnAction(event -> login());
        password.setOnAction(event -> login());
        servidor.setOnAction(event -> login());

        HBox submitRow = new HBox(10, submit, progress);
        submitRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(submit, Priority.ALWAYS);

        VBox connection = new VBox(7,
                text("SERVIDOR DE LA API", "field-label"),
                servidor,
                text("Ejemplo: http://localhost:8080", "field-hint"));
        connection.setPadding(new Insets(14, 0, 0, 0));

        VBox form = new VBox(15,
                new VBox(4, title, subtitle),
                errorBox,
                Ui.field("Usuario", usuario),
                Ui.field("Contraseña", password),
                submitRow,
                Ui.divider(),
                connection
        );
        form.setFillWidth(true);

        card.getChildren().add(form);
        formPanelHolder.getChildren().add(card);
        formPanelHolder.setPadding(new Insets(46, 56, 46, 56));
        formPanelHolder.setAlignment(Pos.CENTER);
        formPanelHolder.setMinWidth(520);
        HBox.setHgrow(formPanelHolder, Priority.ALWAYS);
        return formPanelHolder;
    }

    private Label text(String value, String styleClass) {
        Label label = new Label(value);
        label.getStyleClass().add(styleClass);
        return label;
    }

    private void login() {
        String user = usuario.getText() == null ? "" : usuario.getText().trim();
        String pass = password.getText() == null ? "" : password.getText();
        String url = servidor.getText() == null ? "" : servidor.getText().trim();

        if (user.isBlank() || pass.isBlank()) {
            showError("Completa el usuario y la contraseña.");
            return;
        }
        if (url.isBlank()) {
            showError("Indica la URL del servidor de la API.");
            return;
        }

        hideError();
        setBusy(true);
        config.setBaseUrl(url);
        Async.supply(() -> {
            ApiClient api = new ApiClient(config);
            LoginResponse response = new EntityService(api).login(user, pass);
            if (response == null || response.idUsuario() == null
                    || response.token() == null || response.token().isBlank()) {
                throw new ApiException("El servidor no devolvió una sesión válida.", 500, "/auth/login");
            }
            return response;
        }, response -> {
            setBusy(false);
            onLogin.accept(Session.from(response));
        }, throwable -> {
            setBusy(false);
            showError(throwable instanceof ApiException apiError
                    ? apiError.getMessage()
                    : "No se pudo iniciar sesión. Inténtalo de nuevo.");
        });
    }

    private void setBusy(boolean busy) {
        progress.setVisible(busy);
        progress.setManaged(busy);
        submit.setDisable(busy);
        usuario.setDisable(busy);
        password.setDisable(busy);
        servidor.setDisable(busy);
    }

    private void showError(String message) {
        error.setText(message);
        errorBox.setVisible(true);
        errorBox.setManaged(true);
    }

    private void hideError() {
        errorBox.setVisible(false);
        errorBox.setManaged(false);
    }
}
