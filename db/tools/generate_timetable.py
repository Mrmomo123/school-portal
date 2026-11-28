"""
Generates the clash-free sample weekly timetable that is inserted by db/seed.sql
(4 periods x 6 days for classes 10-A, 10-B and 9-A).

Rule: in every period each of the three teachers teaches exactly one class, so no
teacher is ever booked in two classes at the same time.
  Teachers: Sharma = 2 (Maths = 1), Verma = 3 (Physics = 2, Chemistry = 3), Mehta = 4 (English = 5, History = 7)
Usage:  python generate_timetable.py  >> seed.sql
"""
periods = [("08:00", "08:45"), ("08:45", "09:30"), ("09:45", "10:30"), ("10:30", "11:15")]
rooms = {1: "Room 101", 2: "Room 102", 3: "Room 201"}
rows = []
for day in range(1, 7):
    for p, (s, e) in enumerate(periods):
        k = (day + p) % 2
        if k == 0:     # 9-A has Maths (Sharma) -> 10-A / 10-B share Verma and Mehta
            a9 = (1, 2)
            sci = (2 if (day + p) % 4 < 2 else 3, 3)
            a10a, a10b = (sci, (5, 4)) if day % 2 else ((5, 4), sci)
        else:          # 9-A has English / History (Mehta) -> 10-A / 10-B share Sharma and Verma
            a9 = (5, 4) if p % 2 == 0 else (7, 4)
            sci = (3 if (day + p) % 4 < 2 else 2, 3)
            a10a, a10b = (((1, 2), sci) if day % 2 else (sci, (1, 2)))
        for cls, (sub, t) in ((1, a10a), (2, a10b), (3, a9)):
            rows.append((cls, day, s, e, sub, t, rooms[cls]))

# self-check: no teacher in two places at once
seen = set()
for cls, day, s, e, sub, t, room in rows:
    assert (day, s, t) not in seen, f"teacher {t} double-booked on day {day} at {s}"
    seen.add((day, s, t))

print("INSERT INTO timetable (class_id, day_of_week, start_time, end_time, subject_id, teacher_id, room) VALUES")
print(",\n".join(f"({c},{d},'{s}','{e}',{sub},{t},'{r}')" for c, d, s, e, sub, t, r in rows) + ";")
