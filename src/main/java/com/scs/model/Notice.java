package com.scs.model;

import java.sql.Date;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.Map;

/** UML: Notice.  School-wide (SCHOOL) or class-level (CLASS) announcement. */
public class Notice {

    public static final String SCHOOL = "SCHOOL";
    public static final String CLASS = "CLASS";

    /** Category code -> label, in display order. */
    public static final Map<String, String> CATEGORIES = new LinkedHashMap<>();
    static {
        CATEGORIES.put("GENERAL", "General");
        CATEGORIES.put("ACADEMIC", "Academic");
        CATEGORIES.put("EXAM", "Examination");
        CATEGORIES.put("EVENT", "Event");
        CATEGORIES.put("COMPETITION", "Competition");
        CATEGORIES.put("CLUB", "Club Activity");
        CATEGORIES.put("SPORTS", "Sports");
        CATEGORIES.put("HOLIDAY", "Holiday");
    }

    private int noticeId;
    private String title;
    private String content;
    private String category = "GENERAL";
    private String scope;
    private Integer classId;
    private String className;
    private Integer subjectId;
    private String subjectName;
    private boolean pinned;
    private Date expiryDate;
    private String fileName;
    private String storedName;
    private long fileSize;
    private int postedBy;
    private String postedByName;
    private String postedByRole;
    private Timestamp postedDate;
    private Timestamp updatedAt;
    private boolean expired;     // computed by the DAO against today's date

    public String getCategoryLabel() { return CATEGORIES.getOrDefault(category, category); }
    public boolean isSchoolWide() { return SCHOOL.equals(scope); }
    public String getAudienceLabel() {
        if (isSchoolWide()) return "School-wide";
        return "Class " + className + (subjectName == null ? "" : " · " + subjectName);
    }
    public boolean isHasFile() { return storedName != null; }
    public String getFileSizeLabel() {
        if (fileSize < 1024) return fileSize + " B";
        if (fileSize < 1024 * 1024) return String.format("%.1f KB", fileSize / 1024.0);
        return String.format("%.1f MB", fileSize / (1024.0 * 1024));
    }

    public int getNoticeId() { return noticeId; }
    public void setNoticeId(int noticeId) { this.noticeId = noticeId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public Integer getClassId() { return classId; }
    public void setClassId(Integer classId) { this.classId = classId; }
    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public Integer getSubjectId() { return subjectId; }
    public void setSubjectId(Integer subjectId) { this.subjectId = subjectId; }
    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
    public boolean isPinned() { return pinned; }
    public void setPinned(boolean pinned) { this.pinned = pinned; }
    public Date getExpiryDate() { return expiryDate; }
    public void setExpiryDate(Date expiryDate) { this.expiryDate = expiryDate; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getStoredName() { return storedName; }
    public void setStoredName(String storedName) { this.storedName = storedName; }
    public long getFileSize() { return fileSize; }
    public void setFileSize(long fileSize) { this.fileSize = fileSize; }
    public int getPostedBy() { return postedBy; }
    public void setPostedBy(int postedBy) { this.postedBy = postedBy; }
    public String getPostedByName() { return postedByName; }
    public void setPostedByName(String postedByName) { this.postedByName = postedByName; }
    public String getPostedByRole() { return postedByRole; }
    public void setPostedByRole(String postedByRole) { this.postedByRole = postedByRole; }
    public Timestamp getPostedDate() { return postedDate; }
    public void setPostedDate(Timestamp postedDate) { this.postedDate = postedDate; }
    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
    public boolean isExpired() { return expired; }
    public void setExpired(boolean expired) { this.expired = expired; }
}
