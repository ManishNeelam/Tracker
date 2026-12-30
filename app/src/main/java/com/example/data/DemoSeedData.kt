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
        fullName = "Student",
        email = "student@cvr.ac.in",
        collegeName = "CVR College of Engineering",
        department = "ECE · EE(VLSI DT)",
        semesterLabel = "II Year II Sem • A.Y. 2026-27",
        targetAttendancePct = 75,
        isDemoMode = true,
    )

    // CVR College of Engineering — B.Tech II Year II Semester, 25 Batch, EE(VLSI DT)
    // W.E.F. 28-12-2026 · Room No. 222 MB · Class Teacher: Mr. G. Ravi Kumar Reddy
    val subjects = listOf(
        // Theory & Training
        SubjectItem(
            id = "sub_eca",
            code = "ECA",
            name = "Electronic Circuit Analysis",
            instructor = "Dr. O. Venkata Krishna",
            room = "222 MB",
            credits = 4.0,
            color = SubjectCobalt,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_cs",
            code = "CS",
            name = "Communication Systems",
            instructor = "Dr. T. Padmavathi",
            room = "222 MB",
            credits = 4.0,
            color = SubjectEmerald,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_cpa",
            code = "CPA",
            name = "Computer and Processor Architecture",
            instructor = "Dr. Dhruva R. Rinku",
            room = "222 MB",
            credits = 3.0,
            color = SubjectAmber,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_ldic",
            code = "LDIC",
            name = "Linear and Digital IC Applications",
            instructor = "Dr. K. Lalithendra",
            room = "222 MB",
            credits = 4.0,
            color = SubjectIndigo,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_ddhdl",
            code = "DDHDL-II",
            name = "Digital Design Using HDL-II",
            instructor = "Mr. G. Ravi Kumar Reddy",
            room = "222 MB",
            credits = 3.0,
            color = SubjectRose,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_crt",
            code = "CRT",
            name = "Campus Recruitment Training",
            instructor = "Ms. T. Neethu",
            room = "222 MB",
            credits = 1.0,
            color = SubjectTeal,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_mp",
            code = "MP",
            name = "Minor Programme",
            instructor = "Department Faculty",
            room = "222 MB",
            credits = 2.0,
            color = SubjectCobalt,
            attended = 0,
            total = 0,
        ),
        // Laboratories
        SubjectItem(
            id = "sub_cs_lab",
            code = "CS-L",
            name = "Communication Systems Lab",
            instructor = "Dr. T. Padmavathi, Mr. G. Santhosh Kumar",
            room = "117 MB, 312 MB",
            credits = 1.5,
            color = SubjectEmerald,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_eca_lab",
            code = "ECA-L",
            name = "Electronic Circuit Analysis Lab",
            instructor = "Dr. O. Venkata Krishna, Ms. P. Kavitha, Ms. B. Nireesha",
            room = "314 MB",
            credits = 1.5,
            color = SubjectCobalt,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_ddhdl_lab",
            code = "DDHDL-L",
            name = "Digital Design Using HDL-II Lab",
            instructor = "Mr. G. Ravi Kumar Reddy, Dr. V. Silpa Kesav, Dr. J. Nandini",
            room = "217 MB",
            credits = 1.5,
            color = SubjectRose,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_ldic_lab",
            code = "LDIC-L",
            name = "Linear & Digital IC Applications Lab",
            instructor = "Dr. K. Lalithendra, Mr. G. Ravi Kumar Reddy, Mr. P. Naveen Kumar",
            room = "206 MB",
            credits = 1.5,
            color = SubjectIndigo,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_pcb_lab",
            code = "PCB-L",
            name = "PCB Design Lab",
            instructor = "Ms. Soujanya Saraswathi, Mr. B. Ramesh, Mr. G. Ravi Kumar Reddy",
            room = "221 MB",
            credits = 1.5,
            color = SubjectTeal,
            attended = 0,
            total = 0,
        ),
        SubjectItem(
            id = "sub_mp_lab",
            code = "MP-L",
            name = "Minor Programme Lab",
            instructor = "Department Faculty",
            room = "222 MB",
            credits = 1.5,
            color = SubjectAmber,
            attended = 0,
            total = 0,
        ),
    )

    val timetable = listOf(
        // Monday (W.E.F. 28-12-2026) — Break 11:00–11:10, Lunch 13:10–13:55
        ClassPeriodItem(
            id = "mon_1",
            subjectId = "sub_pcb_lab",
            dayOfWeek = 1,
            startTime = "09:00",
            endTime = "12:10",
            room = "221 MB / 206 MB",
            periodType = "Lab",
            facultyOverride = "PCB Lab B1 / LDIC Lab B2 · Mr. B. Ramesh / Mr. G. Ravi Kumar Reddy",
        ),
        ClassPeriodItem(
            id = "mon_2",
            subjectId = "sub_ddhdl",
            dayOfWeek = 1,
            startTime = "12:10",
            endTime = "13:10",
            room = "222 MB",
            periodType = "Tutorial",
            facultyOverride = "MP / DDHDL-II (T) · Mr. G. Ravi Kumar Reddy",
        ),
        ClassPeriodItem("mon_3", "sub_eca", 1, "13:55", "14:55", "222 MB", "Lecture"),
        ClassPeriodItem("mon_4", "sub_cs", 1, "14:55", "15:55", "222 MB", "Lecture"),

        // Tuesday
        ClassPeriodItem("tue_1", "sub_cpa", 2, "09:00", "10:00", "222 MB", "Lecture"),
        ClassPeriodItem(
            id = "tue_2",
            subjectId = "sub_ddhdl_lab",
            dayOfWeek = 2,
            startTime = "10:00",
            endTime = "12:10",
            room = "217 MB",
            periodType = "Lab",
            facultyOverride = "DDHDL-II Lab · Mr. G. Ravi Kumar Reddy, Dr. V. Silpa Kesav, Dr. J. Nandini",
        ),
        ClassPeriodItem(
            id = "tue_3",
            subjectId = "sub_cs_lab",
            dayOfWeek = 2,
            startTime = "12:10",
            endTime = "13:10",
            room = "117 MB / 221 MB",
            periodType = "Lab",
            facultyOverride = "CS Lab B1 / PCB Lab B2 · Dr. T. Padmavathi / Mr. G. Ravi Kumar Reddy",
        ),
        ClassPeriodItem(
            id = "tue_4",
            subjectId = "sub_cs_lab",
            dayOfWeek = 2,
            startTime = "13:55",
            endTime = "15:55",
            room = "117 MB / 221 MB",
            periodType = "Lab",
            facultyOverride = "CS Lab B1 / PCB Lab B2 · Dr. T. Padmavathi / Mr. G. Ravi Kumar Reddy",
        ),

        // Wednesday
        ClassPeriodItem(
            id = "wed_1",
            subjectId = "sub_crt",
            dayOfWeek = 3,
            startTime = "09:00",
            endTime = "11:00",
            room = "222 MB",
            periodType = "Seminar",
            facultyOverride = "CRT · Ms. T. Neethu",
        ),
        ClassPeriodItem("wed_2", "sub_cs", 3, "11:10", "12:10", "222 MB", "Lecture"),
        ClassPeriodItem(
            id = "wed_3",
            subjectId = "sub_eca_lab",
            dayOfWeek = 3,
            startTime = "12:10",
            endTime = "13:10",
            room = "314 MB / 312 MB",
            periodType = "Lab",
            facultyOverride = "ECA Lab B1 / CS Lab B2 · Ms. P. Kavitha / Dr. T. Padmavathi",
        ),
        ClassPeriodItem(
            id = "wed_4",
            subjectId = "sub_eca_lab",
            dayOfWeek = 3,
            startTime = "13:55",
            endTime = "15:55",
            room = "314 MB / 312 MB",
            periodType = "Lab",
            facultyOverride = "ECA Lab B1 / CS Lab B2 · Ms. P. Kavitha / Dr. T. Padmavathi",
        ),

        // Thursday
        ClassPeriodItem("thu_1", "sub_eca", 4, "09:00", "10:00", "222 MB", "Lecture"),
        ClassPeriodItem("thu_2", "sub_cs", 4, "10:00", "11:00", "222 MB", "Lecture"),
        ClassPeriodItem("thu_3", "sub_ldic", 4, "11:10", "12:10", "222 MB", "Lecture"),
        ClassPeriodItem(
            id = "thu_4",
            subjectId = "sub_cs",
            dayOfWeek = 4,
            startTime = "12:10",
            endTime = "13:10",
            room = "222 MB",
            periodType = "Tutorial",
            facultyOverride = "MP / CS (T) · Dr. T. Padmavathi",
        ),
        ClassPeriodItem("thu_5", "sub_ddhdl", 4, "13:55", "14:55", "222 MB", "Lecture"),
        ClassPeriodItem("thu_6", "sub_cpa", 4, "14:55", "15:55", "222 MB", "Lecture"),

        // Friday
        ClassPeriodItem("fri_1", "sub_ldic", 5, "09:00", "10:00", "222 MB", "Lecture"),
        ClassPeriodItem("fri_2", "sub_cpa", 5, "10:00", "11:00", "222 MB", "Lecture"),
        ClassPeriodItem("fri_3", "sub_ddhdl", 5, "11:10", "12:10", "222 MB", "Lecture"),
        ClassPeriodItem(
            id = "fri_4",
            subjectId = "sub_ldic_lab",
            dayOfWeek = 5,
            startTime = "12:10",
            endTime = "13:10",
            room = "206 MB / 314 MB",
            periodType = "Lab",
            facultyOverride = "LDIC Lab B1 / ECA Lab B2 · Mr. P. Naveen Kumar / Ms. B. Nireesha",
        ),
        ClassPeriodItem(
            id = "fri_5",
            subjectId = "sub_ldic_lab",
            dayOfWeek = 5,
            startTime = "13:55",
            endTime = "15:55",
            room = "206 MB / 314 MB",
            periodType = "Lab",
            facultyOverride = "LDIC Lab B1 / ECA Lab B2 · Mr. P. Naveen Kumar / Ms. B. Nireesha",
        ),

        // Saturday
        ClassPeriodItem("sat_1", "sub_ddhdl", 6, "09:00", "10:00", "222 MB", "Lecture"),
        ClassPeriodItem("sat_2", "sub_eca", 6, "10:00", "11:00", "222 MB", "Lecture"),
        ClassPeriodItem("sat_3", "sub_ldic", 6, "11:10", "12:10", "222 MB", "Lecture"),
        ClassPeriodItem(
            id = "sat_4",
            subjectId = "sub_cpa",
            dayOfWeek = 6,
            startTime = "12:10",
            endTime = "13:10",
            room = "222 MB",
            periodType = "Tutorial",
            facultyOverride = "MP / CPA (T) · Dr. Dhruva R. Rinku",
        ),
        ClassPeriodItem(
            id = "sat_5",
            subjectId = "sub_mp_lab",
            dayOfWeek = 6,
            startTime = "13:55",
            endTime = "15:55",
            room = "222 MB",
            periodType = "Lab",
            facultyOverride = "MP Lab",
        ),
        ClassPeriodItem(
            id = "sat_6",
            subjectId = "sub_ldic",
            dayOfWeek = 6,
            startTime = "13:55",
            endTime = "14:55",
            room = "222 MB",
            periodType = "Tutorial",
            facultyOverride = "LDIC (T) · Dr. K. Lalithendra",
        ),
        ClassPeriodItem(
            id = "sat_7",
            subjectId = "sub_eca",
            dayOfWeek = 6,
            startTime = "14:55",
            endTime = "15:55",
            room = "222 MB",
            periodType = "Tutorial",
            facultyOverride = "ECA (T) · Dr. O. Venkata Krishna",
        ),
    )

    val presetSharedTimetables = listOf(
        SharedTimetableBundle(
            shareCode = "EEVLSIDT-25",
            title = "CVR EE(VLSI DT) II-II · W.E.F 28-12-2026",
            sectionLabel = "EE(VLSI DT) 2-2",
            semesterLabel = "II Year II Sem • A.Y. 2026-27",
            createdByName = "Class Teacher · Mr. G. Ravi Kumar Reddy",
            subjects = subjects,
            periods = timetable,
            isOwnGenerated = false,
        ),
    )

    val assignments: List<AssignmentItem> = emptyList()

    val exams: List<ExamItem> = emptyList()

    val labExperiments = listOf(
        LabExperimentItem("lab_cs_1", "CS-L", "Communication Systems Lab", 1, "Communication Systems — Exp 1 (tap to edit)", "2026-12-28"),
        LabExperimentItem("lab_eca_1", "ECA-L", "Electronic Circuit Analysis Lab", 1, "ECA Lab — Exp 1 (tap to edit)", "2026-12-28"),
        LabExperimentItem("lab_ddhdl_1", "DDHDL-L", "Digital Design Using HDL-II Lab", 1, "DDHDL-II Lab — Exp 1 (tap to edit)", "2026-12-28"),
        LabExperimentItem("lab_ldic_1", "LDIC-L", "Linear & Digital IC Applications Lab", 1, "LDIC Lab — Exp 1 (tap to edit)", "2026-12-28"),
        LabExperimentItem("lab_pcb_1", "PCB-L", "PCB Design Lab", 1, "PCB Lab — Exp 1 (tap to edit)", "2026-12-28"),
        LabExperimentItem("lab_mp_1", "MP-L", "Minor Programme Lab", 1, "MP Lab — Exp 1 (tap to edit)", "2026-12-28"),
    )

    val vaultFiles = listOf(
        VaultFileItem("v_eca", "ECA", "Electronic Circuit Analysis Syllabus", "Slides", "eca_syllabus_2_2.pdf", "—", "W.E.F 28-12"),
        VaultFileItem("v_cs", "CS", "Communication Systems Notes", "Notes", "cs_units_2_2.pdf", "—", "W.E.F 28-12"),
        VaultFileItem("v_cpa", "CPA", "Computer & Processor Architecture", "Notes", "cpa_notes_2_2.pdf", "—", "W.E.F 28-12"),
        VaultFileItem("v_ldic", "LDIC", "Linear & Digital IC Applications", "Notes", "ldic_notes_2_2.pdf", "—", "W.E.F 28-12"),
        VaultFileItem("v_ddhdl", "DDHDL-II", "Digital Design Using HDL-II", "Notes", "ddhdl_ii_2_2.pdf", "—", "W.E.F 28-12"),
        VaultFileItem("v_pcb", "PCB-L", "PCB Design Lab Manual", "Lab Manual", "pcb_lab_manual.pdf", "—", "W.E.F 28-12"),
    )

    // Weekly attendance percentage trend (starts at 0% until classes are logged)
    val weeklyTrendPoints = listOf(
        "W1" to 0f,
        "W2" to 0f,
        "W3" to 0f,
        "W4" to 0f,
        "W5" to 0f,
        "W6" to 0f,
        "W7" to 0f,
    )
}
