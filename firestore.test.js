const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_admin_01";
const BOB_UID = "bob_other_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated requests are denied across collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("students").doc("s1").set({
      userId: ALICE_UID,
      studentId: "STU-001",
      admissionNumber: "ADM-001",
      rollNumber: "R001",
      fullName: "Ayesha Khan",
      email: "ayesha@edu.org",
      courseId: "cs_1",
      classId: "cls_1",
      academicYear: "2026-2027",
      status: "Active",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Owner profile create, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Admin Alice",
      email: "alice@campus.edu",
      institutionName: "Pearson HND Academy",
      academicYear: "2026-2027",
      dateFormat: "yyyy-MM-dd",
      darkMode: false,
      notificationsEnabled: true,
      activeRole: "Administrator",
      gradeAPlusMin: 90,
      gradeAMin: 80,
      gradeBMin: 70,
      gradeCMin: 60,
      gradeDMin: 50,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      institutionName: "St. Jude College",
      activeRole: "Teacher",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      institutionName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );
  // Top-level users list denied
  await assertFails(aliceDb.collection("users").get());
});

test("Students, Teachers, Courses, and Classes CRUD and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Course
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("courses").doc("cs101").set({
      userId: ALICE_UID,
      courseCode: "CS101",
      courseName: "Computer Science",
      description: "Core computing degree",
      duration: "2 Years",
      department: "Computing",
      teacherId: "t1",
      status: "Active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Teacher
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("teachers").doc("t1").set({
      userId: ALICE_UID,
      teacherId: "TCH-001",
      fullName: "Ahmed Khan",
      email: "ahmed@campus.edu",
      phone: "+15550101",
      qualification: "MSc Computer Science",
      specialization: "Software Engineering",
      assignedCourseIds: ["cs101"],
      assignedClassIds: ["cls1"],
      joiningDate: "2024-09-01",
      status: "Active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // ClassRoom
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("classes").doc("cls1").set({
      userId: ALICE_UID,
      className: "HND Computing Year 2",
      section: "A",
      academicYear: "2026-2027",
      teacherId: "t1",
      courseId: "cs101",
      classroom: "Lab 204",
      capacity: 35,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid capacity rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("classes").doc("cls_bad").set({
      userId: ALICE_UID,
      className: "Invalid Class",
      section: "A",
      academicYear: "2026-2027",
      courseId: "cs101",
      capacity: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Student create & partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_1").set({
      userId: ALICE_UID,
      studentId: "STU-2026-001",
      admissionNumber: "ADM-2026-001",
      rollNumber: "101",
      fullName: "Ayesha Khan",
      gender: "Female",
      dateOfBirth: "2005-04-12",
      phone: "+15550202",
      email: "ayesha@student.edu",
      address: "12 Oak Avenue",
      courseId: "cs101",
      classId: "cls1",
      section: "A",
      academicYear: "2026-2027",
      admissionDate: "2026-09-01",
      programLevel: "Undergraduate",
      status: "Active",
      parentName: "Tariq Khan",
      parentContact: "+15550203",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject @DocumentId 'id' in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_2").set({
      id: "stu_2",
      userId: ALICE_UID,
      studentId: "STU-2026-002",
      admissionNumber: "ADM-2026-002",
      rollNumber: "102",
      fullName: "Ali Raza",
      email: "ali@student.edu",
      courseId: "cs101",
      classId: "cls1",
      academicYear: "2026-2027",
      status: "Active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_3").set({
      userId: ALICE_UID,
      studentId: "STU-2026-003",
      admissionNumber: "ADM-2026-003",
      rollNumber: "103",
      fullName: "Future Student",
      email: "future@student.edu",
      courseId: "cs101",
      classId: "cls1",
      academicYear: "2026-2027",
      status: "Active",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );

  // Partial update on student
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_1").update({
      status: "Graduated",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt rejection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("stu_1").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // List query alignment & cross-user denial
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("students").get());
});

test("Attendance, Examinations, Marks, Fees, Timetable, Announcements, Notifications, Users & Audit Logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);

  // Attendance
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("2026-12-03_cls1_stu_1").set({
      userId: ALICE_UID,
      studentId: "stu_1",
      classId: "cls1",
      courseId: "cs101",
      academicYear: "2026-2027",
      date: "2026-12-03",
      status: "Present",
      remarks: "On time",
      recordedBy: "Admin Alice",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Examination
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("examinations").doc("exam_1").set({
      userId: ALICE_UID,
      examCode: "EX-MID-01",
      examName: "Algorithms Midterm",
      examType: "Midterm",
      courseId: "cs101",
      classId: "cls1",
      subject: "Data Structures & Algorithms",
      examDate: "2026-12-10",
      totalMarks: 100,
      passingMarks: 50,
      academicYear: "2026-2027",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Marks valid & invalid (> totalMarks)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("marks").doc("exam_1_stu_1").set({
      userId: ALICE_UID,
      studentId: "stu_1",
      examinationId: "exam_1",
      courseId: "cs101",
      subject: "Data Structures & Algorithms",
      obtainedMarks: 88,
      totalMarks: 100,
      percentage: 88,
      grade: "A",
      passed: true,
      remarks: "Strong performance",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("marks").doc("exam_1_stu_bad").set({
      userId: ALICE_UID,
      studentId: "stu_1",
      examinationId: "exam_1",
      subject: "Data Structures & Algorithms",
      obtainedMarks: 110,
      totalMarks: 100,
      percentage: 100,
      grade: "A+",
      passed: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Fees valid & invalid (paid > total)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fees").doc("fee_1").set({
      userId: ALICE_UID,
      feeCode: "FEE-2026-001",
      studentId: "stu_1",
      studentName: "Ayesha Khan",
      feeType: "Tuition Fee",
      totalAmount: 1500,
      paidAmount: 1000,
      remainingAmount: 500,
      dueDate: "2026-12-31",
      paymentDate: "2026-12-01",
      status: "Partially Paid",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("fees").doc("fee_bad").set({
      userId: ALICE_UID,
      feeCode: "FEE-BAD",
      studentId: "stu_1",
      studentName: "Ayesha Khan",
      feeType: "Tuition Fee",
      totalAmount: 1000,
      paidAmount: 1500,
      remainingAmount: 0,
      dueDate: "2026-12-31",
      status: "Paid",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Timetable
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("timetable").doc("tt_1").set({
      userId: ALICE_UID,
      classId: "cls1",
      courseId: "cs101",
      teacherId: "t1",
      subject: "Data Structures",
      day: "Monday",
      startTime: "09:00",
      endTime: "10:30",
      classroom: "Lab 204",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Announcement & Notification
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("announcements").doc("ann_1").set({
      userId: ALICE_UID,
      title: "Midterm Timetable Published",
      description: "Midterm examinations begin December 10.",
      targetRole: "All",
      publicationDate: "2026-12-03",
      status: "Published",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").set({
      userId: ALICE_UID,
      title: "Welcome",
      message: "Student Management System initialized.",
      readStatus: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Managed User & Audit Log (update on audit_logs forbidden)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("managed_users").doc("mu_1").set({
      userId: ALICE_UID,
      fullName: "Ahmed Khan",
      email: "ahmed@campus.edu",
      role: "Teacher",
      linkedEntityId: "t1",
      status: "Active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").set({
      userId: ALICE_UID,
      actorRole: "Administrator",
      action: "CREATE_STUDENT",
      targetEntity: "Student",
      details: "Enrolled Ayesha Khan (STU-2026-001)",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("audit_logs").doc("log_1").update({
      details: "Tampered",
      updatedAt: pastDate(1000),
    })
  );
});
