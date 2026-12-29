package com.example.data

import com.example.ui.theme.SubjectAmber
import com.example.ui.theme.SubjectCobalt
import com.example.ui.theme.SubjectEmerald
import com.example.ui.theme.SubjectIndigo
import com.example.ui.theme.SubjectRose
import com.example.ui.theme.SubjectTeal

object DemoSeedData {
    val demoProfile = UserProfile(
        userId = "demo-local-user",
        fullName = "Aarav Mehta",
        email = "aarav.mehta@campus.edu",
        collegeName = "Northbridge Institute of Technology",
        department = "Computer Science & Engineering",
        semesterLabel = "Spring 2026 • Sem 6",
        targetAttendancePct = 75,
        isDemoMode = true,
    )

    val subjects = listOf(
        SubjectItem(
            id = "sub_os",
            code = "CS301",
            name = "Operating Systems",
            instructor = "Dr. Priya Nair",
            room = "Block B · 204",
            credits = 4.0,
            color = SubjectCobalt,
            attended = 27,
            total = 32,
        ),
        SubjectItem(
            id = "sub_dbms",
            code = "CS302",
            name = "Database Systems",
            instructor = "Prof. David Chen",
            room = "Block A · 108",
            credits = 4.0,
            color = SubjectEmerald,
            attended = 26,
            total = 28,
        ),
        SubjectItem(
            id = "sub_cn",
            code = "CS304",
            name = "Computer Networks",
            instructor = "Dr. Elena Gomez",
            room = "Block C · 312",
            credits = 3.0,
            color = SubjectAmber,
            attended = 17,
            total = 24,
        ),
        SubjectItem(
            id = "sub_ml",
            code = "CS308",
            name = "Machine Learning",
            instructor = "Prof. Marcus Reid",
            room = "AI Hall · 102",
            credits = 4.0,
            color = SubjectIndigo,
            attended = 21,
            total = 26,
        ),
        SubjectItem(
            id = "sub_lab",
            code = "CS351L",
            name = "Systems & DB Lab",
            instructor = "Ms. Rhea Kapoor",
            room = "Systems Lab 2",
            credits = 2.0,
            color = SubjectTeal,
            attended = 11,
            total = 12,
        ),
        SubjectItem(
            id = "sub_se",
            code = "CS310",
            name = "Software Architecture",
            instructor = "Dr. Samuel Park",
            room = "Block B · 115",
            credits = 3.0,
            color = SubjectRose,
            attended = 18,
            total = 22,
        ),
    )

    val timetable = listOf(
        // Monday
        ClassPeriodItem("p1", "sub_os", 1, "09:00", "09:55", "Block B · 204", "Lecture"),
        ClassPeriodItem("p2", "sub_dbms", 1, "10:10", "11:05", "Block A · 108", "Lecture"),
        ClassPeriodItem("p3", "sub_cn", 1, "11:20", "12:15", "Block C · 312", "Lecture"),
        ClassPeriodItem("p4", "sub_lab", 1, "14:00", "16:00", "Systems Lab 2", "Lab"),
        // Tuesday
        ClassPeriodItem("p5", "sub_ml", 2, "09:00", "09:55", "AI Hall · 102", "Lecture"),
        ClassPeriodItem("p6", "sub_se", 2, "10:10", "11:05", "Block B · 115", "Tutorial"),
        ClassPeriodItem("p7", "sub_os", 2, "11:20", "12:15", "Block B · 204", "Lecture"),
        ClassPeriodItem("p8", "sub_dbms", 2, "14:00", "15:00", "Block A · 108", "Seminar"),
        // Wednesday
        ClassPeriodItem("p9", "sub_cn", 3, "09:00", "09:55", "Block C · 312", "Lecture"),
        ClassPeriodItem("p10", "sub_ml", 3, "10:10", "11:05", "AI Hall · 102", "Lecture"),
        ClassPeriodItem("p11", "sub_se", 3, "13:30", "14:30", "Block B · 115", "Lecture"),
        // Thursday
        ClassPeriodItem("p12", "sub_dbms", 4, "09:00", "09:55", "Block A · 108", "Lecture"),
        ClassPeriodItem("p13", "sub_os", 4, "10:10", "11:05", "Block B · 204", "Tutorial"),
        ClassPeriodItem("p14", "sub_lab", 4, "14:00", "16:00", "Systems Lab 2", "Lab"),
        // Friday
        ClassPeriodItem("p15", "sub_ml", 5, "09:00", "09:55", "AI Hall · 102", "Lecture"),
        ClassPeriodItem("p16", "sub_cn", 5, "10:10", "11:05", "Block C · 312", "Tutorial"),
        ClassPeriodItem("p17", "sub_se", 5, "11:20", "12:15", "Block B · 115", "Lecture"),
        // Saturday (half day + project lab block)
        ClassPeriodItem("p18", "sub_os", 6, "09:30", "10:25", "Block B · 204", "Lecture"),
        ClassPeriodItem("p19", "sub_lab", 6, "10:40", "12:40", "Systems Lab 2", "Lab"),
    )

    val presetSharedTimetables = listOf(
        SharedTimetableBundle(
            shareCode = "ECE-S4-A9X2",
            title = "ECE Semester 4 — Section A",
            sectionLabel = "ECE-S4-A",
            semesterLabel = "Spring 2026 • Sem 4",
            createdByName = "Batch Rep · Kavya R.",
            subjects = listOf(
                SubjectItem("ece_dsp", "EC401", "Digital Signal Processing", "Dr. A. Kulkarni", "ECE · 201", 4.0, SubjectCobalt, 18, 20),
                SubjectItem("ece_vlsi", "EC402", "VLSI Design", "Prof. M. Iyer", "ECE · 205", 4.0, SubjectIndigo, 17, 20),
                SubjectItem("ece_comm", "EC403", "Analog Communications", "Dr. R. Menon", "ECE · 104", 3.0, SubjectEmerald, 16, 20),
                SubjectItem("ece_mc", "EC404", "Microcontrollers", "Prof. S. Verma", "Embedded · 110", 3.0, SubjectAmber, 15, 20),
                SubjectItem("ece_lab1", "EC451L", "DSP & HDL Lab", "Ms. N. Rao", "VLSI Lab 1", 2.0, SubjectTeal, 10, 10),
            ),
            periods = listOf(
                ClassPeriodItem("ec_p1", "ece_dsp", 1, "09:00", "09:55", "ECE · 201", "Lecture"),
                ClassPeriodItem("ec_p2", "ece_vlsi", 1, "10:10", "11:05", "ECE · 205", "Lecture"),
                ClassPeriodItem("ec_p3", "ece_lab1", 1, "14:00", "16:30", "VLSI Lab 1", "Lab"),
                ClassPeriodItem("ec_p4", "ece_comm", 2, "09:00", "09:55", "ECE · 104", "Lecture"),
                ClassPeriodItem("ec_p5", "ece_mc", 2, "10:10", "11:05", "Embedded · 110", "Tutorial"),
                ClassPeriodItem("ec_p6", "ece_dsp", 3, "09:00", "09:55", "ECE · 201", "Lecture"),
                ClassPeriodItem("ec_p7", "ece_vlsi", 4, "10:10", "11:05", "ECE · 205", "Lecture"),
                ClassPeriodItem("ec_p8", "ece_lab1", 5, "13:30", "16:00", "VLSI Lab 1", "Lab"),
                ClassPeriodItem("ec_p9", "ece_comm", 6, "09:30", "10:25", "ECE · 104", "Seminar"),
            ),
            isOwnGenerated = false,
        ),
        SharedTimetableBundle(
            shareCode = "CSE-S6-B4K7",
            title = "CSE Semester 6 — Section B",
            sectionLabel = "CSE-S6-B",
            semesterLabel = "Spring 2026 • Sem 6",
            createdByName = "Batch Rep · Rohan D.",
            subjects = subjects,
            periods = timetable,
            isOwnGenerated = false,
        ),
    )

    val assignments = listOf(
        AssignmentItem(
            id = "a1",
            subjectCode = "CS301",
            facultyName = "Dr. Priya Nair",
            title = "CPU Scheduling Simulator (MLFQ)",
            description = "Implement Multi-Level Feedback Queue in C++ with turnaround and wait-time charts.",
            dueDateIso = "2026-12-27", // Overdue sample
            priority = TaskPriority.CRITICAL,
            status = AssignmentStatus.IN_PROGRESS,
        ),
        AssignmentItem(
            id = "a2",
            subjectCode = "CS304",
            facultyName = "Dr. Elena Gomez",
            title = "TCP Congestion Control Analysis",
            description = "Compare Reno vs Cubic throughput traces from ns-3 simulation runs.",
            dueDateIso = "2027-01-01",
            priority = TaskPriority.HIGH,
            status = AssignmentStatus.PENDING,
        ),
        AssignmentItem(
            id = "a3",
            subjectCode = "CS302",
            facultyName = "Prof. David Chen",
            title = "B+ Tree Indexing Benchmark",
            description = "Benchmark PostgreSQL range queries with and without composite B+ tree index.",
            dueDateIso = "2027-01-04",
            priority = TaskPriority.MEDIUM,
            status = AssignmentStatus.PENDING,
        ),
        AssignmentItem(
            id = "a4",
            subjectCode = "CS308",
            facultyName = "Prof. Marcus Reid",
            title = "Gradient Descent Notebook",
            description = "Submit vectorized linear regression notebook with learning-rate sweep plots.",
            dueDateIso = "2026-12-22",
            priority = TaskPriority.LOW,
            status = AssignmentStatus.COMPLETED,
        ),
        AssignmentItem(
            id = "a5",
            subjectCode = "CS310",
            facultyName = "Dr. Samuel Park",
            title = "Event-Driven Architecture RFC",
            description = "Draft 4-page architecture decision record comparing Kafka vs RabbitMQ.",
            dueDateIso = "2027-01-08",
            priority = TaskPriority.MEDIUM,
            status = AssignmentStatus.IN_PROGRESS,
        ),
    )

    val exams = listOf(
        ExamItem("e1", "CS304", "CIA-1 Written Assessment", "CIA-1", "2026-12-18", "Block C · 312", maxMarks = 30.0, obtainedMarks = 26.5),
        ExamItem("e2", "CS301", "CIA-1 Operating Systems", "CIA-1", "2026-12-20", "Block B · 204", maxMarks = 30.0, obtainedMarks = 24.0),
        ExamItem("e3", "CS304", "CIA-2 Quiz & Problem Set", "CIA-2", "2027-01-04", "Block C · 312", maxMarks = 25.0, obtainedMarks = null),
        ExamItem("e4", "CS301", "Midterm Theory Exam", "Midterm", "2027-01-11", "Exam Hall A", maxMarks = 50.0, obtainedMarks = null),
        ExamItem("e5", "CS302", "DBMS Practical Evaluation", "Practical", "2027-01-15", "Systems Lab 1", maxMarks = 40.0, obtainedMarks = null),
        ExamItem("e6", "CS308", "ML Foundations Midterm", "Midterm", "2027-01-19", "Exam Hall B", maxMarks = 50.0, obtainedMarks = null),
    )

    val labExperiments = listOf(
        // Systems & DB Lab (CS351L)
        LabExperimentItem("l1", "CS351L", "Systems & DB Lab", 1, "POSIX Threads & Mutex Locks", "2026-11-28", performed = true, recordWritten = true, submitted = true, facultySigned = true),
        LabExperimentItem("l2", "CS351L", "Systems & DB Lab", 2, "Producer-Consumer Semaphores", "2026-12-05", performed = true, recordWritten = true, submitted = true, facultySigned = true),
        LabExperimentItem("l3", "CS351L", "Systems & DB Lab", 3, "SQL Query Plan & Indexing", "2026-12-19", performed = true, recordWritten = true, submitted = true, facultySigned = false),
        LabExperimentItem("l4", "CS351L", "Systems & DB Lab", 4, "Deadlock Detection Algorithm", "2026-12-26", performed = true, recordWritten = true, submitted = false, facultySigned = false),
        LabExperimentItem("l5", "CS351L", "Systems & DB Lab", 5, "PostgreSQL RLS Policies", "2027-01-02", performed = true, recordWritten = false, submitted = false, facultySigned = false),
        LabExperimentItem("l6", "CS351L", "Systems & DB Lab", 6, "Virtual Memory Paging Lab", "2027-01-09", performed = false, recordWritten = false, submitted = false, facultySigned = false),
        // Networks & ML Lab (CS352L)
        LabExperimentItem("l7", "CS352L", "Networks & ML Lab", 1, "Socket Chat Server (TCP/UDP)", "2026-12-03", performed = true, recordWritten = true, submitted = true, facultySigned = true),
        LabExperimentItem("l8", "CS352L", "Networks & ML Lab", 2, "Wireshark TLS Handshake Capture", "2026-12-10", performed = true, recordWritten = true, submitted = false, facultySigned = false),
        LabExperimentItem("l9", "CS352L", "Networks & ML Lab", 3, "Logistic Regression Classifier", "2026-12-24", performed = true, recordWritten = false, submitted = false, facultySigned = false),
        LabExperimentItem("l10", "CS352L", "Networks & ML Lab", 4, "K-Means Clustering Evaluation", "2027-01-07", performed = false, recordWritten = false, submitted = false, facultySigned = false),
    )

    val vaultFiles = listOf(
        VaultFileItem("f1", "CS301", "OS Unit 1–3 Lecture Slides", "Slides", "os_units_1_3.pdf", "4.8 MB", "2d ago"),
        VaultFileItem("f2", "CS302", "DBMS Normalization Cheat Sheet", "Notes", "dbms_normal_forms.pdf", "1.2 MB", "5d ago"),
        VaultFileItem("f3", "CS304", "Past Midterm Paper (2025)", "Past Paper", "cn_midterm_2025.pdf", "2.1 MB", "1w ago"),
        VaultFileItem("f4", "CS351L", "Systems Lab Manual v4", "Lab Manual", "cs351l_manual_v4.pdf", "6.4 MB", "2w ago"),
        VaultFileItem("f5", "CS308", "Semester Progress Report", "Report", "classtrack_sem6_summary.pdf", "840 KB", "Today"),
    )

    // Weekly attendance percentage trend for the custom Compose Canvas chart
    val weeklyTrendPoints = listOf(
        "W1" to 88f,
        "W2" to 84f,
        "W3" to 81f,
        "W4" to 78f,
        "W5" to 82f,
        "W6" to 85f,
        "W7" to 83f,
    )
}
