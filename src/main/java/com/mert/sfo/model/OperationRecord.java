package com.mert.sfo.model;

import java.util.ArrayList;
import java.util.List;

public class OperationRecord {
    public String id;
    public String timestamp;
    public String rootFolder;
    public List<MoveEntry> moves = new ArrayList<>();
}
