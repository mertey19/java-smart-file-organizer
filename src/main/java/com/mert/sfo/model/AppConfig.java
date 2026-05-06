package com.mert.sfo.model;

import java.util.HashMap;
import java.util.Map;

public class AppConfig {
    public boolean includeSubfolders = false;
    public boolean ignoreHidden = true;
    public boolean autoOrganizeNewFiles = false;
    public boolean createCategoryFolders = true;
    public int monitorSettleSeconds = 3;
    public String lastFolder = "";
    public Map<String, String> customRules = new HashMap<>();
    public Map<String, Integer> statsFilesPerCategory = new HashMap<>();
    public int totalOrganized = 0;
    public String lastOrganizedIso = null;
}
