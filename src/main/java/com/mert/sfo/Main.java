package com.mert.sfo;

import com.mert.sfo.ui.MainFrame;

import javax.swing.*;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Path dataDir = Paths.get("data");
            MainFrame frame = new MainFrame(dataDir);
            frame.setVisible(true);
        });
    }
}
