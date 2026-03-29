package com.bizstudio;

import javafx.application.Platform;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;

import java.awt.*;
import java.io.*;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class UpdaterController implements Initializable {
    public Button cancelButton;
    public Button okButton;
    public Label messageText;
    public ProgressBar progressBar;

    private static final String UPDATE_URL = "https://bizstudio.github.io/update";
    private static final String OUTPUT_FILE = "package.zip";
    private static final String OUTPUT_DIR = String.format("%s/AppData/Local/FluxVend POS/app", System.getProperty("user.home"));

    ExecutorService executor = Executors.newFixedThreadPool(1);

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        cancelButton.setOnAction(event -> System.exit(0));
        progressBar.progressProperty().addListener((observable, oldValue, newValue) -> {
            okButton.setVisible(newValue.doubleValue() == 1);
            okButton.setManaged(newValue.doubleValue() == 1);
        });
    }


    public void update() {
        AtomicBoolean isDownloading = new AtomicBoolean(false);
        this.executor.execute(() -> {
            try {
                URL url = new URL(UPDATE_URL);
                URLConnection connection = url.openConnection();
                int fileSize = connection.getContentLength();
                InputStream is = connection.getInputStream();
                FileOutputStream fos = new FileOutputStream("update.zip");
                byte[] buffer = new byte[1024];
                int read;
                int totalRead = 0;
                while ((read = is.read(buffer)) > 0) {
                    totalRead += read;
                    fos.write(buffer, 0, read);
                    progressBar.setProgress((double) totalRead / fileSize);
                }
                fos.close();
                is.close();
                progressBar.setProgress(1);
                messageText.setText("Update downloaded");
                //wait for 1 second
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                isDownloading.set(true);
            } catch (IOException e) {
                messageText.setText("Update failed");
                progressBar.setVisible(false);
                progressBar.setManaged(false);
                okButton.setVisible(false);
                okButton.setManaged(false);
                cancelButton.setText("Exit");
                e.printStackTrace();
            }
        });

        this.executor.execute(() -> {
            try {
                while (isDownloading.get()) {
                    Thread.sleep(10);
                }
                Platform.runLater(() -> {
                    messageText.setText("Installing update");
                    progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
                });
                unzip(OUTPUT_FILE, OUTPUT_DIR);
                Platform.runLater(() -> {
                    messageText.setText("Update installed");
                    progressBar.setProgress(1);
                    okButton.setText("Open FluxVend");
                    cancelButton.setText("Exit");
                    okButton.setOnAction(event -> {
                        startFluxVend();
                        System.exit(0);
                    });

                });
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        });
    }

    public void mockUpdate() {
        progressBar.setVisible(true);
        progressBar.setManaged(true);
        Consumer<Double> progress = (p) -> {
            Platform.runLater(() -> {
                progressBar.setProgress(p);
                if (p >= 1.0) {
                    messageText.setText("Update downloaded");
                    progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
                    messageText.setText("Installing update");
                    progressBar.setProgress(1);
                    messageText.setText("Update installed");
                    okButton.setText("Open FluxVend");
                    cancelButton.setText("Exit");
                }
            });
        };
        this.executor.execute(() -> {
            try {
                double progressValue = 0;
                while (progressValue < 1) {
                    progressValue += 0.001;
                    progress.accept(progressValue);
                    Thread.sleep(10);
                }

            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        });


        this.executor.execute(() -> {
            try {
                while (progressBar.getProgress() < 1) {
                    Thread.sleep(10);
                }
                Platform.runLater(() -> {
                    messageText.setText("Installing update");
                    progressBar.setProgress(ProgressBar.INDETERMINATE_PROGRESS);
                });
                Thread.sleep(3000);
                Platform.runLater(() -> {
                    messageText.setText("Update installed");
                    progressBar.setProgress(1);
                    okButton.setText("Open FluxVend");
                    cancelButton.setText("Exit");
                    okButton.setOnAction(event -> {
                        startFluxVend();
                        System.exit(0);
                    });
                });
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        });
    }

    private void unzip(String zipFilePath, String destDir) {
        File dir = new File(destDir);
        if (!dir.exists()) dir.mkdirs();
        byte[] buffer = new byte[1024];
        FileInputStream fis;
        try {
            fis = new FileInputStream(zipFilePath);
            ZipInputStream zis = new ZipInputStream(fis);
            ZipEntry zipEntry = zis.getNextEntry();
            while (zipEntry != null) {
                String fileName = zipEntry.getName();
                File newFile = new File(destDir + File.separator + fileName);
                if (zipEntry.isDirectory()) {
                    if (!newFile.isDirectory() && !newFile.mkdirs()) {
                        throw new IOException("Failed to create directory " + newFile);
                    }
                } else {
                    // fix for Windows-created archives
                    File parent = newFile.getParentFile();
                    if (!parent.isDirectory() && !parent.mkdirs()) {
                        throw new IOException("Failed to create directory " + parent);
                    }
                    // write file content
                    FileOutputStream fos = new FileOutputStream(newFile);
                    int len;
                    while ((len = zis.read(buffer)) > 0) {
                        fos.write(buffer, 0, len);
                    }
                    fos.close();
                    zis.closeEntry();
                }
                zipEntry = zis.getNextEntry();
            }
            zis.closeEntry();
            zis.close();
            fis.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

    }

    private void startFluxVend() {
        String appHome = String.format("%s/AppData/Local/FluxVend POS", System.getProperty("user.home"));
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("win")) {
            os = "win";
        } else if (os.contains("mac")) {
            os = "mac";
        } else {
            os = "linux";
        }
        System.out.println("OS: " + os);
        String filename = String.format("%s/FluxVend POS%s", appHome,switch (os) {
            case "win" -> ".exe";
            case "mac" -> ".app";
            default -> "";
        });

        String command = switch (os) {
            case "win" -> "cmd /c start " + filename;
            case "mac" -> "open " + filename;
            default -> filename;
        };

        try {
            Path filePath = Paths.get(filename);
            if (Desktop.isDesktopSupported()) {
                Desktop desktop = Desktop.getDesktop();
                desktop.open(filePath.toFile());
            } else {
                Runtime.getRuntime().exec(command);
            }
        } catch (IOException e) {
            System.err.println("Error launching application: " + e.getMessage());
        }
    }

}