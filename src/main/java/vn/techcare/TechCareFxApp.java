package vn.techcare;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import vn.techcare.ui.MainController;
import vn.techcare.ui.TechCareFacade;
import vn.techcare.ui.UiKit;

public class TechCareFxApp extends Application {

    private ConfigurableApplicationContext context;
    private Throwable startupError;

    @Override
    public void init() {
        try {
            context = new SpringApplicationBuilder(TechCareApplication.class)
                    .web(WebApplicationType.NONE)
                    .headless(false)
                    .run(getParameters().getRaw().toArray(String[]::new));
        } catch (Throwable ex) {
            startupError = ex;
        }
    }

    @Override
    public void start(Stage stage) {
        if (startupError != null || context == null) {
            String detail = startupError != null ? startupError.getMessage() : "Không xác định";
            UiKit.showError(null, """
                    Không thể khởi động TechCare hoặc kết nối cơ sở dữ liệu MySQL.

                    Hãy kiểm tra MySQL đang chạy và cấu hình mật khẩu trong application-local.properties hoặc biến DB_PASSWORD.
                    Chi tiết: %s""".formatted(detail));
            Platform.exit();
            return;
        }

        UiKit.LoadedView<MainController> mainView = UiKit.loadFxml("/fxml/TechCareMain.fxml");
        mainView.controller().initData(context.getBean(TechCareFacade.class));

        Scene scene = new Scene(mainView.root(), 1240, 780);
        UiKit.applyStylesheet(scene);

        stage.setTitle("TechCare — Hệ thống Quản lý Sửa chữa Máy tính");
        stage.setMinWidth(980);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        if (context != null) {
            context.close();
        }
        Platform.exit();
    }
}
