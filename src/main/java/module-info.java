module com.bizstudio {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;


    opens com.bizstudio to javafx.fxml;
    exports com.bizstudio;
}