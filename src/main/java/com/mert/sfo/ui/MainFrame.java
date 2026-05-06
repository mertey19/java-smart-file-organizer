package com.mert.sfo.ui;

import com.mert.sfo.model.AppConfig;
import com.mert.sfo.model.PreviewItem;
import com.mert.sfo.service.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

public class MainFrame extends JFrame {
    private final ConfigService configService;
    private final HistoryService historyService;
    private final OrganizerService organizerService = new OrganizerService();
    private final FolderMonitorService monitorService = new FolderMonitorService();
    private AppConfig config;
    private RuleEngine ruleEngine;

    private final JLabel folderLabel = new JLabel("No folder selected");
    private final JLabel countLabel = new JLabel("Files detected: 0");
    private final JTextArea logArea = new JTextArea();
    private final JTextArea statsArea = new JTextArea();
    private final JTable previewTable;
    private final DefaultTableModel previewModel;
    private final JCheckBox subfolders = new JCheckBox("Include subfolders");
    private final JCheckBox hidden = new JCheckBox("Ignore hidden files");
    private final JCheckBox auto = new JCheckBox("Auto organize new files");
    private final JCheckBox createFolders = new JCheckBox("Create category folders");
    private final DefaultListModel<String> customRulesModel = new DefaultListModel<>();
    private final JList<String> customRulesList = new JList<>(customRulesModel);
    private final JTextField extField = new JTextField(6);
    private final JTextField catField = new JTextField(10);

    private Path selectedFolder;
    private List<PreviewItem> currentPlan = List.of();

    public MainFrame(Path dataDir) {
        super("Smart File Organizer (Java)");
        this.configService = new ConfigService(dataDir.resolve("config.json"));
        this.historyService = new HistoryService(dataDir.resolve("history.json"));
        this.config = configService.load();
        this.ruleEngine = new RuleEngine(config.customRules);

        previewModel = new DefaultTableModel(new Object[]{"File", "Current location", "Target folder", "Category"}, 0);
        previewTable = new JTable(previewModel);
        initUi();
        loadConfigToUi();
    }

    private void initUi() {
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLayout(new BorderLayout(8, 8));

        JPanel top = new JPanel(new GridLayout(3, 1));
        JPanel row1 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton choose = new JButton("Choose Folder");
        choose.addActionListener(e -> chooseFolder());
        row1.add(new JLabel("Folder:")); row1.add(folderLabel); row1.add(choose);
        top.add(row1);
        JPanel row2 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        row2.add(countLabel);
        top.add(row2);
        JPanel row3 = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton scan = new JButton("Scan");
        JButton dry = new JButton("Dry Run");
        JButton organize = new JButton("Organize");
        JButton undo = new JButton("Undo Last");
        scan.addActionListener(e -> scan());
        dry.addActionListener(e -> { scan(); log("Dry run completed."); });
        organize.addActionListener(e -> organize());
        undo.addActionListener(e -> undoLast());
        row3.add(scan); row3.add(dry); row3.add(organize); row3.add(undo);
        top.add(row3);
        add(top, BorderLayout.NORTH);

        JSplitPane center = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        center.setResizeWeight(0.7);
        center.setLeftComponent(new JScrollPane(previewTable));
        JPanel right = new JPanel(new BorderLayout());
        statsArea.setEditable(false);
        right.add(new JScrollPane(statsArea), BorderLayout.NORTH);
        JPanel settings = new JPanel(new GridLayout(6, 1));
        settings.setBorder(BorderFactory.createTitledBorder("Settings"));
        subfolders.addActionListener(e -> saveSettings());
        hidden.addActionListener(e -> saveSettings());
        createFolders.addActionListener(e -> saveSettings());
        auto.addActionListener(e -> { saveSettings(); restartMonitor(); });
        settings.add(subfolders); settings.add(hidden); settings.add(auto); settings.add(createFolders);
        JPanel ruleForm = new JPanel();
        JButton addRule = new JButton("Add rule");
        addRule.addActionListener(e -> addRule());
        ruleForm.add(extField); ruleForm.add(catField); ruleForm.add(addRule);
        settings.add(ruleForm);
        JButton removeRule = new JButton("Remove selected rule");
        removeRule.addActionListener(e -> removeSelectedRule());
        settings.add(removeRule);
        right.add(settings, BorderLayout.CENTER);
        right.add(new JScrollPane(customRulesList), BorderLayout.SOUTH);
        center.setRightComponent(right);
        add(center, BorderLayout.CENTER);

        logArea.setEditable(false);
        add(new JScrollPane(logArea), BorderLayout.SOUTH);
    }

    private void chooseFolder() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            selectedFolder = chooser.getSelectedFile().toPath();
            folderLabel.setText(selectedFolder.toString());
            config.lastFolder = selectedFolder.toString();
            configService.save(config);
            refreshFileCount();
            restartMonitor();
        }
    }

    private void loadConfigToUi() {
        subfolders.setSelected(config.includeSubfolders);
        hidden.setSelected(config.ignoreHidden);
        auto.setSelected(config.autoOrganizeNewFiles);
        createFolders.setSelected(config.createCategoryFolders);
        customRulesModel.clear();
        for (Map.Entry<String, String> e : config.customRules.entrySet()) customRulesModel.addElement(e.getKey() + " -> " + e.getValue());
        if (config.lastFolder != null && !config.lastFolder.isBlank()) {
            selectedFolder = Paths.get(config.lastFolder);
            folderLabel.setText(config.lastFolder);
            refreshFileCount();
        }
        refreshStats();
    }

    private void saveSettings() {
        config.includeSubfolders = subfolders.isSelected();
        config.ignoreHidden = hidden.isSelected();
        config.autoOrganizeNewFiles = auto.isSelected();
        config.createCategoryFolders = createFolders.isSelected();
        configService.save(config);
    }

    private void refreshFileCount() {
        if (selectedFolder == null) return;
        try {
            int n = organizerService.scanFiles(selectedFolder, ruleEngine, config).size();
            countLabel.setText("Files detected: " + n);
        } catch (Exception e) {
            log("Scan error: " + e.getMessage());
        }
    }

    private void scan() {
        if (selectedFolder == null) return;
        try {
            currentPlan = organizerService.plan(selectedFolder, ruleEngine, config);
            previewModel.setRowCount(0);
            for (PreviewItem i : currentPlan) {
                previewModel.addRow(new Object[]{i.source.getFileName().toString(), i.source.toString(), i.target.toString(), i.category});
            }
            log("Scanned " + currentPlan.size() + " files.");
        } catch (Exception e) {
            log("Scan failed: " + e.getMessage());
        }
    }

    private void organize() {
        if (selectedFolder == null) return;
        if (currentPlan.isEmpty()) scan();
        if (currentPlan.isEmpty()) return;
        int ok = JOptionPane.showConfirmDialog(this, "Move " + currentPlan.size() + " files?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        List<String> errors = organizerService.execute(selectedFolder, currentPlan, config, historyService, this::log);
        configService.save(config);
        refreshStats();
        refreshFileCount();
        if (!errors.isEmpty()) log("Errors:\n" + String.join("\n", errors));
        scan();
    }

    private void undoLast() {
        log(organizerService.undoLast(historyService, this::log));
        refreshFileCount();
    }

    private void addRule() {
        String ext = extField.getText().trim();
        String cat = catField.getText().trim();
        if (ext.isBlank() || cat.isBlank()) return;
        String normalized = RuleEngine.normalizeExt(ext);
        config.customRules.put(normalized, cat);
        ruleEngine = new RuleEngine(config.customRules);
        configService.save(config);
        loadConfigToUi();
        refreshFileCount();
    }

    private void removeSelectedRule() {
        String item = customRulesList.getSelectedValue();
        if (item == null) return;
        String ext = item.split(" -> ")[0];
        config.customRules.remove(ext);
        ruleEngine = new RuleEngine(config.customRules);
        configService.save(config);
        loadConfigToUi();
        refreshFileCount();
    }

    private void refreshStats() {
        StringBuilder sb = new StringBuilder();
        sb.append("Total organized: ").append(config.totalOrganized).append("\n");
        sb.append("Last organized: ").append(config.lastOrganizedIso == null ? "-" : config.lastOrganizedIso).append("\n");
        sb.append("By category:\n");
        config.statsFilesPerCategory.forEach((k, v) -> sb.append("  ").append(k).append(": ").append(v).append("\n"));
        statsArea.setText(sb.toString());
    }

    private void log(String text) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(text + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void restartMonitor() {
        monitorService.stop();
        if (!config.autoOrganizeNewFiles || selectedFolder == null) return;
        try {
            monitorService.start(selectedFolder, p -> organizerService.organizeSingle(selectedFolder, p, ruleEngine, config, historyService, this::log), this::log);
        } catch (Exception e) {
            log("Monitor error: " + e.getMessage());
        }
    }
}
