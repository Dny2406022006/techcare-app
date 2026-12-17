package vn.techcare;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import vn.techcare.ui.TechCareFacade;
import vn.techcare.ui.TechCareFrame;
import vn.techcare.ui.UiKit;

import javax.swing.JOptionPane;
import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;

@SpringBootApplication
public class TechCareApplication {

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "false");
        UiKit.installLookAndFeel();

        try {
            ConfigurableApplicationContext context = new SpringApplicationBuilder(TechCareApplication.class)
                    .web(WebApplicationType.NONE)
                    .headless(false)
                    .run(args);

            if (!GraphicsEnvironment.isHeadless()) {
                EventQueue.invokeLater(() -> {
                    TechCareFrame frame = new TechCareFrame(context.getBean(TechCareFacade.class));
                    frame.addWindowListener(new java.awt.event.WindowAdapter() {
                        @Override
                        public void windowClosed(java.awt.event.WindowEvent e) {
                            context.close();
                        }
                    });
                    frame.setVisible(true);
                });
            }
        } catch (Exception ex) {
            if (!GraphicsEnvironment.isHeadless()) {
                String errorMessage = """
                        Không thể khởi động TechCare hoặc kết nối cơ sở dữ liệu MySQL.

                        Hãy kiểm tra MySQL đang chạy và cấu hình mật khẩu trong application-local.properties hoặc biến DB_PASSWORD.
                        Chi tiết: %s""".formatted(ex.getMessage());
                JOptionPane.showMessageDialog(
                        null,
                        errorMessage,
                        "Lỗi khởi động hệ thống",
                        JOptionPane.ERROR_MESSAGE
                );
            }
            throw ex;
        }
    }
}
