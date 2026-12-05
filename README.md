# SakuHadir

Attendance tracking right in your pocket.

A lightweight, offline mobile attendance tracker designed exclusively for teachers and activity leaders allowing instant student check-offs without requiring students to download an app or connect to the internet.

## About SakuHadir

Many digital attendance systems require every student to own a smartphone, have mobile data, or scan QR codes one by one. SakuHadir takes a simpler approach: a single device in the teacher's or leader's hand is all you need.

It is ideal for daily classroom roll calls, extracurricular activities (such as Scouting), and field sessions that demand speed and reliability without depending on an internet connection.

## Key Features

- Offline-First & Local Storage: All student rosters and attendance records are stored directly on your device in a lightweight local JSON format, working smoothly even in areas with zero signal.
- Fast Check-Off & Complete Statuses: Mark students as Present (with automatic live timestamps), Sick, Excused, or Absent, complete with a Notes field for additional remarks.
- Student Roster Management: Easily add or remove student records directly within the app.
- Summary & Excel Export (.xlsx): Export attendance logs anytime into a clean, structured Excel spreadsheet ready for printing or sharing.
- UI Customization: Supports interface theme settings (including a comfortable dark mode) engineered for smooth performance and a low memory footprint.
- Free & Non-Commercial: Free to use for schools, educators, and activity leaders with no subscriptions or ads.

## Tech Stack

Built with a focus on a small binary size, minimal RAM usage, and snappy mobile responsiveness:

- Core & Backend: Rust and Tauri v2
- Frontend: HTML5, Tailwind CSS, and Vanilla JavaScript
- Data Storage: Local JSON Storage
- Report Generation: Native Rust Excel Generator (.xlsx)

## How to Use

1. Download the App: Go to the Releases page in this repository and download the latest Android installer (.apk).
2. Install on the Teacher's Device: Install the APK on the smartphone used to record attendance.
3. Add Your Roster: Open the student management tab and enter your list of students or members.
4. Take Attendance: Tap each student's attendance status during your session.
5. Export Reports: Switch to the summary tab and tap the export button to save the report as an .xlsx file.

## License

This project is open-source and released under the MIT License. Feel free to use, study, or adapt it for your classroom or organization.
