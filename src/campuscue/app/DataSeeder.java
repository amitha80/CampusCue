package campuscue.app;

import campuscue.exceptions.DataAccessException;
import campuscue.model.Admin;
import campuscue.model.Bookmark;
import campuscue.model.Club;
import campuscue.model.ClubEvent;
import campuscue.model.ClubGroup;
import campuscue.model.ClubRepresentative;
import campuscue.model.Conference;
import campuscue.model.Event;
import campuscue.model.EventStatus;
import campuscue.model.Notification;
import campuscue.model.NotificationType;
import campuscue.model.Registration;
import campuscue.model.RegistrationStatus;
import campuscue.model.Reminder;
import campuscue.model.ReminderStatus;
import campuscue.model.Student;
import campuscue.model.User;
import campuscue.model.Workshop;
import campuscue.util.AppInfo;
import campuscue.util.PasswordUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Creates the starting data on first launch (when users.csv is empty):
 * <ul>
 *   <li>the official clubs and associations of {@value AppInfo#UNIVERSITY} (clubs.csv),
 *       each with one active representative account;</li>
 *   <li>the real club events announced in the campus webmaster emails for semester 1,
 *       mirrored into semester 2 (+{@value #MIRROR_WEEKS} weeks, same weekday) so they all
 *       show as upcoming. No made-up calendar events are added. The academic year is the
 *       one containing today (from July onwards, the year starting now);</li>
 *   <li>a handful of demo events dated relative to today so the demo always shows a
 *       deadline alert, a timetable conflict, a full event, pending/rejected
 *       submissions and a reminder that fires two minutes after the first launch.</li>
 * </ul>
 * Demo passwords are listed in README.md; change them before a real deployment.
 */
public final class DataSeeder {

    public static final String EMAIL_DOMAIN = AppInfo.EMAIL_DOMAIN;
    public static final String ADMIN_EMAIL = "admin" + EMAIL_DOMAIN;
    public static final String ADMIN_PASSWORD = "Admin@123";
    public static final String CLUB_PASSWORD = "Club@1234";
    public static final String STUDENT_PASSWORD = "Student@123";

    /** clubId, name, S(tudent club)/P(rofessional), category, description, representative, email user. */
    private static final String[][] CLUBS = {
            {"CLB-GROOVE", "Groove (Dance Club)", "S", "Dance",
                    "Organises and competes in inter- and intra-university Western and Eastern dance events "
                            + "across solo, duet and group categories.", "Riya Menon", "groove"},
            {"CLB-TREBLE", "Treble (Music Club)", "S", "Music",
                    "Musical performances, original compositions and concerts for campus events like Sparks "
                            + "and Jashn.", "Arjun Nair", "treble"},
            {"CLB-PARIBHASHA", "Paribhasha (Drama & Theatre Club)", "S", "Drama",
                    "Acting, scriptwriting, street plays (Nukkad Natak), stand-up comedy and theatre festivals.",
                    "Ishaan Kapoor", "paribhasha"},
            {"CLB-SHADES", "Shades (Art Club)", "S", "Arts",
                    "Visual arts through exhibitions like Artex, workshops and campus event decor.",
                    "Fatima Al Mansoori", "shades"},
            {"CLB-OHCROP", "Oh Crop (Design Club)", "S", "Design",
                    "The official graphic design and visual communication club: event branding, video editing "
                            + "and the annual yearbook.", "Karan Shetty", "ohcrop"},
            {"CLB-REFLECTIONS", "Reflections (Photography Club)", "S", "Photography",
                    "Covers campus festivals, talks and workshops, and hosts photography and short-film "
                            + "competitions.", "Neha Pillai", "reflections"},
            {"CLB-EXPRESSIONS", "Expressions (Public Speaking & Literary Club)", "S", "Literary",
                    "Debates, poetry competitions, storytelling sessions and public speaking workshops.",
                    "Omar Siddiqui", "expressions"},
            {"CLB-FLUMMOXED", "Flummoxed (Quiz Club)", "S", "Quiz",
                    "Trivia challenges and preparation for inter-university quiz competitions across the UAE.",
                    "Aditya Rao", "flummoxed"},
            {"CLB-FASHION", "Fashion Club", "S", "Fashion",
                    "Known on campus as Allure. Fashion showcases and flagship events such as Drape and Mr. & Ms. Sparks.",
                    "Zara Sheikh", "fashion"},
            {"CLB-MAD", "M.A.D. Club (Make a Difference)", "S", "Social",
                    "Social & environment club: sustainability drives, blood donation camps, recycling "
                            + "initiatives and community outreach like Spectrum.", "Meera Krishnan", "mad"},
            {"CLB-SUPERNOVA", "Supernova (Astronomy Club)", "S", "Science",
                    "Astronomy and quantum physics: stargazing sessions, telescope-building workshops and "
                            + "astrophotography.", "Rohan Iyer", "supernova"},
            {"CLB-WSC", "Wall Street Club (WSC)", "S", "Finance",
                    "Student-run finance, economics and management club focused on financial literacy and "
                            + "market concepts.", "Vikram Joshi", "wsc"},
            {"CLB-SPORTS", "Sports Club", "S", "Sports",
                    "Intra-year tournaments, inter-university athletic meets and the annual BITS Sports "
                            + "Festival (BSF).", "Hamza Qureshi", "sports"},
            {"CLB-GUILD", "The Guild (Gaming & Esports)", "S", "Gaming",
                    "The campus gaming and esports club.", "Nikhil Varma", "guild"},
            {"CLB-ACM", "ACM & ACM-W", "P", "Technical",
                    "Association for Computing Machinery: computer science, competitive programming, AI/ML, "
                            + "cybersecurity and women in computing.", "Kiran Rao", "acm"},
            {"CLB-IEEE", "IEEE & WIE", "P", "Technical",
                    "Institute of Electrical and Electronics Engineers and Women in Engineering: technical "
                            + "workshops and women in STEM.", "Priya Raman", "ieee"},
            {"CLB-AOEE", "AOEE (Association of Electronic Engineers)", "P", "Technical",
                    "The departmental association for Electrical and Electronics Engineering students.",
                    "Siddharth Bhat", "aoee"},
            {"CLB-ASME", "ASME (American Society of Mechanical Engineers)", "P", "Technical",
                    "Connects mechanical engineering students with industry practices and technical "
                            + "competitions.", "Yusuf Rahman", "asme"},
            {"CLB-SAE", "SAE (Society of Automotive Engineers)", "P", "Technical",
                    "Automotive engineering, design and fabrication.", "Aarav Gupta", "sae"},
            {"CLB-AICHE", "AIChE (American Institute of Chemical Engineers)", "P", "Technical",
                    "The professional chapter for chemical engineering students.", "Divya Suresh", "aiche"},
            {"CLB-CHIMERA", "Chimera (Biotechnology Association)", "P", "Science",
                    "Represents biotechnology students through technical events and workshops.",
                    "Ananya Kulkarni", "chimera"},
            {"CLB-SKYLINE", "Skyline Association", "P", "Technical",
                    "Civil and architectural engineering initiatives.", "Faisal Ahmed", "skyline"},
            {"CLB-IEI", "IEI (Institution of Engineers - India)", "P", "Technical",
                    "Multi-disciplinary engineering student chapter.", "Tanvi Deshpande", "iei"},
            {"CLB-SWE", "SWE (Society of Women Engineers)", "P", "Career",
                    "Supports and advocates for women pursuing engineering careers.", "Sneha Reddy", "swe"},
            {"CLB-GDGOC", "GDGoC (Google Developer Group on Campus)", "P", "Technical",
                    "Industry-backed developer community: software development, cloud computing and "
                            + "hackathons.", "Varun Shah", "gdgoc"},
            {"CLB-MTC", "MTC (Microsoft Tech Club)", "P", "Technical",
                    "Industry-backed tech community: software development, cloud computing and hackathons.",
                    "Pranav Kumar", "mtc"},
            {"CLB-CIIE", "CIIE (Center for Innovation, Incubation and Entrepreneurship)", "P", "Entrepreneurship",
                    "Supports student startups, business ideation and entrepreneurial leadership.",
                    "Layla Haddad", "ciie"},
            {"CLB-IFOR", "Team IFOR (Intelligent Flying Objects for Reconnaissance)", "P", "Technical",
                    "The official multidisciplinary drone and autonomous aerial robotics research team.",
                    "Abhinav Sinha", "ifor"},
            {"CLB-MAHASAT", "MAHASAT", "P", "Science",
                    "Student satellite and space-technology initiative.", "Ishita Banerjee", "mahasat"},
    };

    /**
     * Semester-1 events (Sep–Dec) are moved this many weeks forward into semester 2 (Feb–May).
     * 22 weeks keeps the weekday: 3 Sep 2026 (Thu) becomes 4 Feb 2027 (Thu).
     */
    static final int MIRROR_WEEKS = 22;
    private static final Pattern DATE_TOKEN = Pattern.compile("\\{([+-]\\d+)\\}");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    /**
     * The academic-year calendar. Columns: organiser clubId (or ADMIN), semester ("1", "2", or "M" =
     * real semester-1 event mirrored into semester 2), MM-dd, start, end, type (W = workshop,
     * C = conference/talk, E = club event), title, category, venue, capacity, extra 1 (instructor /
     * speaker / activity type), extra 2 (duration / talk format), description.
     */
    private static final String[][] CALENDAR = {
            // Every event below is a real club event from the campus webmaster emails (24 Aug – 2 Dec 2026).
            // The date column holds the ORIGINAL email date; "M" rows are mirrored into semester 2 by adding
            // MIRROR_WEEKS weeks (same weekday, Sep–Dec -> Feb–May) so they show as upcoming in the demo.
            // {+N} / {-N} in a description expands to the event date plus/minus N days (e.g. "4 Feb").
            // Where an email gave no clock time or room, a placeholder is used and the description says so.
            // Joint events are owned by one club and name the partner in the title.
            {"CLB-GDGOC", "M", "09-03", "11:30", "13:00", "E", "GDG Essentials", "Technical",
                    "TP Room", "120", "Intro session", "",
                    "Meet the GDGoC council and explore the AI/ML, cybersecurity, web and bioinformatics domains. Free pizza and a hoodie giveaway."},
            {"CLB-IFOR", "M", "09-03", "12:00", "14:00", "E", "IFOR Orientation", "Technical",
                    "Lab 329", "100", "Orientation", "",
                    "See the drones, robots and prototypes Team IFOR builds and find out how to join. Pizza included."},
            {"CLB-GDGOC", "M", "09-08", "10:30", "15:00", "E", "GDGoC Membership Stall", "Technical",
                    "Vending Machine Area", "300", "Membership drive", "",
                    "Join or renew your GDGoC membership. Games and challenges with rewards at the stall."},
            {"CLB-ACM", "M", "09-09", "11:00", "13:00", "W", "The Broken Brief – Day 1: Cursor Workshop (ACM-W)",
                    "Technical", "Room 333", "60", "Manish Jamwal, CTO of TryNoCode", "2 hours",
                    "Opening workshop and theme release of ACM-W's Broken Brief tournament. Bring a laptop and create a Cursor account first."},
            {"CLB-IFOR", "M", "09-09", "17:30", "18:30", "W", "Robotics 001: Robotics Fundamentals", "Technical",
                    "Online", "150", "Team IFOR", "1 hour",
                    "Circuits, components and hardware logic with live demos. Slides shared with everyone who attends."},
            {"CLB-GDGOC", "M", "09-10", "12:05", "12:55", "W", "Vibe Coding 101 – Session 1: Tools & Tech Stack",
                    "Technical", "Campus (room on registration)", "60", "GDGoC team", "50 minutes",
                    "First of three sessions (also {+4} and {+7}) on building and deploying a full-stack app with AI tools. Bring a laptop."},
            {"CLB-IEEE", "M", "09-10", "11:00", "13:00", "E", "CTRL+DEBATE: IEEE Tech Debate", "Technical",
                    "G34", "60", "Debate", "",
                    "Technical debates across five tracks (EVs, AI data centres, surveillance, AGI, wildcard). AED 300 prize pool. End time not stated."},
            {"CLB-FASHION", "M", "09-11", "13:00", "17:00", "E", "Allure Auditions – Day 2", "Fashion",
                    "Auditorium", "100", "Auditions", "",
                    "Auditions for models, designers and editors. The Fashion Club runs as 'Allure' on campus."},
            {"CLB-GDGOC", "M", "09-14", "11:10", "12:55", "W", "Vibe Coding 101 – Session 2: Development Sprint",
                    "Technical", "Campus (room on registration)", "60", "GDGoC team", "2 class hours",
                    "Turn your idea into a working full-stack web app with the help of AI."},
            {"CLB-ACM", "M", "09-14", "13:00", "13:50", "E", "ACM-W Orientation", "Technical",
                    "G-34", "150", "Orientation", "",
                    "Meet the ACM-W council, see this semester's plans and the new loyalty points. Free pizza, open to everyone."},
            {"CLB-IEI", "M", "09-15", "18:30", "20:00", "C", "Engineers Day Panel: Over- or Under-Engineered?",
                    "Technical", "Online (Google Meet)", "300",
                    "Dr. Kiran Chakravarthula, Rakesh Rathi, Brahmishtha Bhattacharjee", "Panel discussion",
                    "Engineers Day 2026 panel with VNRVJIET on finding the sweet spot in engineering design."},
            {"CLB-IEEE", "M", "09-15", "09:00", "14:00", "E", "Engineers' Gauntlet (WIE)", "Technical",
                    "G23 / Online", "80", "Competition", "",
                    "Four days, four disciplines ({+0} – {+3}): mech × civil (day 1, G23), bio × chem (day 2, online), electrical (day 3, G23), CS (day 4, online). AED 50 prize."},
            {"CLB-SHADES", "M", "09-16", "11:10", "13:00", "W", "Tote Bag Painting Workshop", "Arts",
                    "Room 277", "30", "Team SHADES", "2 class hours",
                    "Paint your own tote bag; all materials provided. AED 7 members, AED 12 non-members."},
            {"CLB-SWE", "M", "09-16", "12:05", "13:50", "E", "Questverse: Cybersecurity Challenge", "Technical",
                    "Vending Machine Area", "80", "Team challenge", "",
                    "Four 2-minute levels (CS, biotech, cybersecurity, chemistry) with a live leaderboard. Win AED 40."},
            {"CLB-SUPERNOVA", "M", "09-16", "12:00", "13:00", "E", "Supernova Orientation", "Science",
                    "TP Room", "150", "Orientation", "",
                    "Meet the team and see the year's calendar, projects and competitions. Moved back a day because of lab hours."},
            {"CLB-OHCROP", "M", "09-16", "10:30", "14:00", "E", "Oh Crop Membership Drive", "Design",
                    "Vending Machine Area", "300", "Membership drive", "",
                    "Membership stall on {+0} and {+1} with games, food coupons and a free lucky draw for AED 50."},
            {"CLB-MTC", "M", "09-16", "12:00", "13:00", "E", "Mediathon 3.0 Kickoff (with Reflexions)", "Technical",
                    "Campus", "100", "Competition", "",
                    "Shoot photos on your theme and build a BPDC portfolio website. Workshop {+5}, shoot {+6} – {+8}, website day {+9}, results {+14}. Time not stated."},
            {"CLB-GDGOC", "M", "09-17", "12:05", "12:55", "W", "Vibe Coding 101 – Session 3: Hosting & Deployment",
                    "Technical", "Campus (room on registration)", "60", "GDGoC team", "50 minutes",
                    "Take your app live so others can use it."},
            {"CLB-EXPRESSIONS", "M", "09-20", "09:00", "23:59", "E", "Poetry & Prose Writing Competition",
                    "Literary", "Online submission", "200", "Writing competition", "",
                    "Theme: Odysseys & Paths. Submissions close {+0}. Free for members, AED 5 otherwise."},
            {"CLB-OHCROP", "M", "09-22", "12:05", "12:55", "W", "Design Glow-Up: 3-Day Canva Workshop", "Design",
                    "Lab 332", "50", "Oh Crop team", "3 × 50 minutes",
                    "Day 1 today (free), Day 2 on {+1} in Lab 336, Day 3 on {+2} in the TP Room with a mystery-theme competition (AED 50 prize)."},
            {"CLB-SUPERNOVA", "M", "09-24", "14:00", "16:00", "C", "TEDxBITSPilaniDubai", "Other",
                    "Auditorium", "300", "Speakers from a range of fields", "TEDx talks",
                    "An afternoon of TEDx talks on campus. Limited seats, first come first served."},
            {"CLB-GDGOC", "M", "09-25", "12:00", "23:59", "E", "BitNBuild'26 – UAE Regional Qualifier", "Technical",
                    "Hybrid", "200", "Hackathon", "",
                    "36-hour hackathon ({+0} 12:00 – {+1} 23:59) with AI/ML, blockchain and web problem statements."},
            {"CLB-IEI", "M", "09-25", "17:00", "18:00", "C", "Alumni Talk: Beyond AI – The Human Skills That Matter",
                    "Career", "Online (Google Meet)", "300", "Apeksha Asthana, founder of Eleven01", "Alumni talk",
                    "Which human skills matter in an AI-first world, and how to stay relevant."},
            {"CLB-ACM", "M", "09-26", "10:00", "17:00", "E", "Code & Chaos (ACM-W)", "Technical",
                    "Online", "100", "Coding battle", "",
                    "Multi-round online coding battle with surprise constraints. Teams of 1–4, free. End time not stated."},
            {"CLB-WSC", "M", "09-26", "16:00", "18:00", "C", "From CFA to M&A: A Career Conversation", "Finance",
                    "TP Room", "150", "Yasser Ansari, CFA – M&A Consultant, Grant Thornton UAE", "Guest talk",
                    "Mergers and acquisitions, deal execution and the CFA journey."},
            {"CLB-IEEE", "M", "09-28", "12:00", "14:00", "W", "Cell by Cell: Excel Crash Course (WIE)", "Technical",
                    "Venue TBA", "60", "IEEE WIE team", "2 hours",
                    "Hands-on Excel workshop. Day 2 ({+1}) is an online biotech data-mystery dashboard competition."},
            {"CLB-IFOR", "M", "09-29", "11:00", "14:00", "E", "IFOR Membership Stall", "Technical",
                    "Near the Vending Machine, Ground Floor", "200", "Membership drive", "",
                    "Meet the team and sign up. Also on {+1}."},
            {"CLB-IEI", "M", "09-30", "12:00", "13:00", "W", "The Outbreak: Interactive Epidemiology Workshop",
                    "Science", "Lab 336", "50", "IEI BPDC", "1 hour",
                    "Investigate a fictional campus outbreak step by step using evidence and data. Certificates and treats."},
            {"CLB-IEEE", "M", "10-03", "09:00", "13:00", "E", "CampusOps Hackathon – Final Evaluation", "Technical",
                    "Venue TBA", "80", "Hackathon", "",
                    "Solve real campus operations problems with technology. AED 650 prize pool. Time and venue not stated."},
            {"CLB-IEI", "M", "10-06", "12:00", "13:00", "E", "The Grand Hack (with WIE)", "Technical",
                    "Lab 332 (kickoff) / G23 (finals)", "80", "Hackathon", "",
                    "One problem, four discipline tracks. Kickoff {+0} in Lab 332; final pitches {+1} 08:30–13:00 in G23. AED 200 in prizes."},
            {"CLB-GDGOC", "M", "10-07", "10:15", "13:00", "E", "Kryptex Campus Treasure Hunt", "Technical",
                    "Vending Machine Area (start)", "100", "Puzzle hunt", "",
                    "Crack clues across four campus areas. Prizes AED 100/60/30 plus a hoodie giveaway. End time not stated."},
            {"CLB-EXPRESSIONS", "M", "10-07", "11:15", "13:55", "E", "Bookish Treasure Hunt", "Literary",
                    "Near Vending Machine Area", "80", "Treasure hunt", "",
                    "Literary riddles hidden around campus and three treasures to find."},
            {"CLB-SWE", "M", "10-09", "18:00", "19:00", "C", "Beyond the Degree – Alumni Session", "Career",
                    "Online (Google Meet)", "200", "Kannan Saxena, Solution Specialist, Erba Diagnostics", "Alumni talk",
                    "Life after BITS: moving from university into biotech and healthcare."},
            {"CLB-IFOR", "M", "10-10", "18:00", "19:00", "W", "ROBO 002: CAD Workshop", "Technical",
                    "Online", "150", "Team IFOR", "1 hour",
                    "Introduction to computer-aided design. Sign up for Onshape with a student licence first."},
            {"CLB-ASME", "M", "10-12", "13:00", "13:50", "W", "Onshape CAD 101 + Fidget Spinner Challenge", "Technical",
                    "Lab 332", "45", "Sai Waingankar (CAD expert)", "7th hour, two days",
                    "Learn Onshape and design motion converters; design challenge on {+1}. Free for members, AED 5 otherwise."},
            {"CLB-GROOVE", "M", "10-14", "18:25", "21:25", "E", "Sparks Group Dance Competition", "Dance",
                    "Auditorium (G07/08)", "400", "Competition", "",
                    "Group dance competition on the final day of Sparks ({-2} – {+0})."},
            {"CLB-ACM", "M", "10-15", "04:00", "23:59", "E", "Open Agent Hackathon (GenAI.Works)", "Technical",
                    "Online", "200", "Hackathon", "",
                    "Global AI-agent hackathon shared by ACM BPDC. Build window {+0} 04:00 – {+5} 04:00 GST; up to $20,000 in prizes."},
            {"CLB-SUPERNOVA", "M", "10-26", "09:00", "17:00", "E", "Supernova × SpacePoint Satellite Hackathon", "Science",
                    "Hybrid", "100", "Hackathon", "",
                    "{+0} – {+10}. Teams of 3–5 build a prototype or CAD model with open satellite data."},
            {"CLB-ACM", "M", "10-30", "12:00", "14:00", "E", "What the Hack?! 2.0 – Showdown (with MTC)", "Technical",
                    "Room 334", "100", "Hackathon", "",
                    "Online building {-12} – {-2}, submissions {-1}, offline judging {+0}. Co-hosted with Microsoft Tech Club. Time not stated."},
            {"CLB-GDGOC", "M", "10-31", "12:00", "23:59", "E", "Hack-O-Ween Online CTF", "Technical",
                    "Online", "200", "CTF", "",
                    "36-hour CTF ({+0} 12:00 – {+1} 23:59 GST): crypto, web, forensics and more. AED 250 prize pool."},
            {"CLB-CHIMERA", "M", "11-02", "09:00", "15:00", "E", "CSI Vol. 10", "Science",
                    "Near Vending Machine Area", "100", "Investigation game", "",
                    "Investigate multiple crime scenes and crack the case. Teams of up to 4; AED 200 prize."},
            {"CLB-WSC", "M", "11-02", "12:00", "13:00", "W", "Stock Market 101: Trading & Chart Reading", "Finance",
                    "TP Room", "150", "Wall Street Club with Wall Street 101", "1 hour",
                    "Fundamentals of trading and reading charts."},
            {"CLB-IEI", "M", "11-03", "10:00", "15:30", "E", "Defuse It If You Can 2.0 (with IEEE)", "Technical",
                    "G34", "100", "Competition", "",
                    "Bomb-defusal style technical challenge run with IEEE BPDC."},
            {"CLB-ACM", "M", "11-04", "12:00", "13:00", "C", "Weaponizing LLMs: The Emerging Threats of AI", "Technical",
                    "TP Room", "150", "Prof. Mohammed M. Alani (RIT Dubai), ACM Distinguished Speaker", "ACM talk",
                    "Deepfakes, AI-driven malware and social engineering. Certificates for all participants."},
            {"CLB-SHADES", "M", "11-04", "09:00", "15:00", "E", "Henna Stall", "Arts",
                    "Outside Library", "200", "Stall", "",
                    "Get henna done by Shades artists."},
            {"CLB-SWE", "M", "11-04", "13:00", "13:50", "W", "The Art of Asking: Prompt Engineering Basics", "Technical",
                    "Lab 333", "50", "SWE BPDC", "50 minutes",
                    "Learn to write prompts that get better results from AI tools."},
            {"CLB-IFOR", "M", "11-04", "18:00", "19:00", "W", "Robotics 003: AI in Robotics", "Technical",
                    "Online", "150", "Team IFOR", "1 hour",
                    "Prompt engineering, basic ROS and virtual environments for robotics."},
            {"CLB-GDGOC", "M", "11-09", "09:00", "17:00", "E", "IDEAVERSE Ideathon (with IEI)", "Entrepreneurship",
                    "Campus", "100", "Ideathon", "",
                    "Runs {+0} – {+2}. Co-hosted with IEI BPDC. Times not stated."},
            {"CLB-REFLECTIONS", "M", "11-09", "11:00", "13:00", "W", "Intro to Sports Photography (Nikon Youth Program)",
                    "Photography", "Room G07", "80", "Arya Chitra, General Manager, Nikon Youth Program", "2 hours",
                    "Hands-on sports photography workshop by Reflexions, the media house of BPDC."},
            {"CLB-CHIMERA", "M", "11-10", "18:00", "19:00", "C", "Alumni Talk: Lost Down Under – Tips to Living Abroad",
                    "Career", "Online (Google Meet)", "200", "Mr. Jawahar", "Alumni talk",
                    "Practical advice on studying and living abroad."},
            {"CLB-OHCROP", "M", "11-10", "10:00", "14:00", "E", "Spider-Verse Hunt", "Design",
                    "Vending Machine Area", "150", "Tech game", "",
                    "Design-themed tech game running {+0} – {+2}."},
            {"CLB-REFLECTIONS", "M", "11-11", "09:00", "23:59", "E", "Photo Zine Competition: Someplace, Home (with Edboard)",
                    "Photography", "Online submission", "200", "Competition", "",
                    "Photography zine competition; submissions close {+0} at 23:59."},
            {"CLB-IEEE", "M", "11-12", "19:30", "20:30", "C", "The WIE Mic: Finding Your Place in Cyber", "Career",
                    "Online (Google Meet)", "200", "Swati Ranjith (CyberSisters.org, CPX)", "Online talk",
                    "Navigating cybersecurity careers from zero."},
            {"CLB-ACM", "M", "11-14", "16:00", "18:00", "W", "ACMplish Workshop Series", "Technical",
                    "Online", "200", "ACM BPDC", "4 weekend sessions",
                    "Cloud, data analytics & Power BI, agentic AI and cybersecurity on weekends from {+0} to {+22}. Certificates included."},
            {"CLB-GDGOC", "M", "11-16", "10:00", "23:59", "E", "Breaking Bytes 24-Hour Hackathon", "Technical",
                    "Campus", "150", "Hackathon", "",
                    "24-hour underground hackathon, {+0} – {+1} from 10:00. Teams of 1–4."},
            {"CLB-IEEE", "M", "11-16", "09:00", "14:00", "E", "Million Dollar Ideathon (WIE)", "Entrepreneurship",
                    "Campus", "50", "Ideathon", "",
                    "Pitch how you would invest $1 million. Theme reveal {+0} 09:00, pitching {+1}. End time not stated."},
            {"CLB-MTC", "M", "11-18", "11:00", "14:00", "E", "Power BI Live Data Challenge", "Technical",
                    "Lab 336", "60", "Competition", "",
                    "Analyse a mystery-theme dataset in Power BI. Online prep workshop {-1} 19:00–20:00. AED 100/75 prizes."},
            {"CLB-IFOR", "M", "11-18", "08:00", "17:00", "E", "Fix The Bot Hackathon", "Technical",
                    "Online", "60", "Hackathon", "",
                    "{+0} – {+1}, teams of 1–3. AED 50/20 prizes; free for IFOR members."},
            {"CLB-FLUMMOXED", "M", "11-19", "10:00", "14:30", "E", "QuickWit: The 60-Second Brain Sprint", "Quiz",
                    "Vending Machine Area", "200", "Walk-in quiz", "",
                    "60-second sprint of puzzles, logic, word games and pop culture with a live leaderboard."},
            {"CLB-SWE", "M", "11-19", "10:10", "14:45", "E", "QRcade: Campus QR Treasure Hunt (with IEI)", "Social",
                    "Vending Machine Area", "100", "Treasure hunt", "",
                    "Pixel-themed QR riddle hunt across campus for teams of 2–4."},
            {"CLB-MTC", "M", "11-22", "15:00", "17:00", "W", "Microsoft Monthly: TensorFlow Deep Learning", "Technical",
                    "Online", "150", "Nishal", "2 hours",
                    "Tensors, neural networks and real-world use cases in TensorFlow. Free."},
            {"CLB-MTC", "M", "11-28", "15:00", "17:00", "W", "Microsoft Monthly: Build with MediaPipe", "Technical",
                    "Online", "150", "Neil", "2 hours",
                    "Build interactive AI-powered apps with Google MediaPipe. Free."},
            {"CLB-CHIMERA", "M", "11-30", "13:30", "15:10", "E", "BioForge 2026: Biotech Business Sprint", "Science",
                    "Campus", "80", "Pitch competition", "",
                    "One-day sprint on 'Mission Mars'; brief released at 08:00, live pitches 13:30–15:10. AED 200 prize."},
            {"CLB-ACM", "M", "11-30", "09:00", "14:00", "E", "Hack After Hours 2026 (ACM-W)", "Technical",
                    "Campus", "120", "Hackathon", "",
                    "24-hour hackathon, {+0} – {+1} (rescheduled). Teams of 3–4, AED 1,200 prize pool."},
    };

    private DataSeeder() {
    }

    /** @return true if starting data was created */
    public static boolean seedIfEmpty(AppContext ctx) throws DataAccessException {
        if (ctx.users().count() > 0) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now(ctx.getClock()).withSecond(0).withNano(0);
        LocalDate today = now.toLocalDate();
        // One hash for all demo club accounts keeps first launch fast (each PBKDF2 hash costs ~150 ms).
        String clubHash = PasswordUtil.hash(CLUB_PASSWORD);
        String studentHash = PasswordUtil.hash(STUDENT_PASSWORD);

        // ------------------------------------------------------------ clubs and accounts
        Admin admin = new Admin(ctx.users().nextId(), "Student Affairs Office", ADMIN_EMAIL,
                PasswordUtil.hash(ADMIN_PASSWORD), true, now);
        List<Club> clubs = new ArrayList<>();
        List<User> users = new ArrayList<>();
        users.add(admin);
        Map<String, User> organisers = new LinkedHashMap<>();
        organisers.put("ADMIN", admin);
        for (String[] c : CLUBS) {
            Club club = new Club(c[0], c[1], "P".equals(c[2]) ? ClubGroup.PROFESSIONAL_ASSOCIATION
                    : ClubGroup.STUDENT_CLUB, c[3], c[4]);
            clubs.add(club);
            ClubRepresentative rep = new ClubRepresentative(ctx.users().nextId(), c[5], c[6] + EMAIL_DOMAIN,
                    clubHash, true, now, club.getClubId(), club.getName());
            users.add(rep);
            organisers.put(club.getClubId(), rep);
        }
        // a second Paribhasha representative who signed up and awaits admin activation
        users.add(new ClubRepresentative(ctx.users().nextId(), "Dev Malhotra", "newrep" + EMAIL_DOMAIN, clubHash,
                false, now, "CLB-PARIBHASHA", "Paribhasha (Drama & Theatre Club)"));
        Student aisha = new Student(ctx.users().nextId(), "Aisha Khan", "aisha" + EMAIL_DOMAIN, studentHash, true, now);
        aisha.setInterests("technical;ai;machine learning;career");
        users.add(aisha);
        Student rahul = new Student(ctx.users().nextId(), "Rahul Verma", "rahul" + EMAIL_DOMAIN, studentHash, true, now);
        rahul.setInterests("music;sports;dance;cultural");
        users.add(rahul);
        ctx.clubs().saveAll(clubs);
        ctx.users().saveAll(users);

        // ------------------------------------------------------------ academic-year calendar
        int ayStart = today.getMonthValue() >= 7 ? today.getYear() : today.getYear() - 1;
        List<Event> events = new ArrayList<>();
        for (String[] r : CALENDAR) {
            LocalDate date;
            if ("M".equals(r[1])) {
                // original semester-1 date, mirrored into semester 2 on the same weekday
                date = LocalDate.parse(ayStart + "-" + r[2]).plusWeeks(MIRROR_WEEKS);
            } else {
                date = LocalDate.parse(("1".equals(r[1]) ? ayStart : ayStart + 1) + "-" + r[2]);
            }
            User organiser = organisers.get(r[0]);
            Event e = newEvent(ctx, r[5], r[10], r[11], organiser);
            fill(e, r[6], r[7], expandDates(r[12], date), date, r[3], r[4], r[8], Integer.parseInt(r[9]));
            e.setOrganiserId(organiser.getUserId());
            e.setStatus(EventStatus.APPROVED);
            LocalDateTime announced = date.minusDays(21).atTime(10, 0);
            e.setCreatedAt(announced.isBefore(now) ? announced : now);
            events.add(e);
        }

        // ------------------------------------------------------------ live demo events (relative to today)
        User acm = organisers.get("CLB-ACM");
        User gdgoc = organisers.get("CLB-GDGOC");
        User treble = organisers.get("CLB-TREBLE");
        User sports = organisers.get("CLB-SPORTS");
        User ciie = organisers.get("CLB-CIIE");

        Workshop ml = workshop(ctx, "Intro to Machine Learning with Java", "Technical",
                "Build a simple classifier from scratch and learn the core ideas behind machine learning.",
                today.plusDays(3), "10:00", "13:00", "Computer Lab 2", 40, "Dr. Meera Nair", "3 hours, bring a laptop");
        approve(ml, acm, now, events);
        Workshop hack = workshop(ctx, "Hackathon Prep Bootcamp", "Technical",
                "Team formation, idea pitching and a crash course on rapid prototyping.",
                today.plusDays(3), "11:00", "12:30", "Computer Lab 4", 30, "GDGoC leads", "90 minutes");
        approve(hack, gdgoc, now, events);
        Conference panel = new Conference(ctx.events().nextId());
        fill(panel, "Careers in Tech: Industry Panel", "Career",
                "Engineers and recruiters from leading companies discuss internships, interviews and first jobs.",
                today.plusDays(5), "14:00", "16:00", "Main Auditorium", 200);
        panel.setSpeaker("Industry panel (5 speakers)");
        panel.setConferenceType("Panel discussion");
        approve(panel, admin, now, events);
        ClubEvent openMic = clubEvent(ctx, "Open Mic Night", "Music",
                "Sing, play or just enjoy an evening of live student performances.",
                today.plusDays(3), "18:00", "20:30", "Central Atrium", 60, treble, "Live performances");
        approve(openMic, treble, now, events);
        ClubEvent futsal = clubEvent(ctx, "Inter-Hostel Futsal Cup", "Sports",
                "Knock-out five-a-side tournament between hostel teams. Limited team slots!",
                today.plusDays(10), "07:00", "11:00", "Futsal Court", 2, sports, "Tournament");
        approve(futsal, sports, now, events);
        Conference funding = new Conference(ctx.events().nextId());
        fill(funding, "Startup Funding 101", "Entrepreneurship",
                "How seed funding works, what investors look for and how to pitch your idea.",
                today.plusDays(1), "17:00", "18:30", "Incubation Centre", 80);
        funding.setSpeaker("Ananya Desai, Angel Investor");
        funding.setConferenceType("Guest lecture");
        LocalDateTime soon = now.plusHours(20);
        funding.setRegistrationDeadline(soon.isBefore(funding.getStartDateTime()) ? soon
                : funding.getStartDateTime().minusHours(1));
        approve(funding, ciie, now, events);

        Workshop git = workshop(ctx, "Git & GitHub Essentials", "Technical",
                "Branches, pull requests and resolving merge conflicts without panic.",
                today.plusDays(7), "15:00", "17:00", "Computer Lab 1", 50, "Kiran Rao", "2 hours");
        submitted(git, acm, now, EventStatus.PENDING, events);
        ClubEvent bands = clubEvent(ctx, "Battle of the Bands", "Music",
                "Student bands compete for the annual trophy.",
                today.plusDays(14), "17:00", "21:00", "Open Amphitheatre", 300, treble, "Competition");
        submitted(bands, treble, now, EventStatus.PENDING, events);
        ClubEvent jam = clubEvent(ctx, "Late Night Jam", "Music", "Acoustic jam session.",
                today.plusDays(4), "21:00", "23:30", "Hostel Common Room", 25, treble, "Jam session");
        jam.setAdminNote("Hostel common rooms are unavailable after 10 pm");
        submitted(jam, treble, now, EventStatus.REJECTED, events);
        ctx.events().saveAll(events);

        // ------------------------------------------------------------ student activity
        register(ctx, aisha, ml, now);
        register(ctx, aisha, hack, now);       // overlaps the ML workshop -> conflict warning
        register(ctx, aisha, futsal, now);
        register(ctx, rahul, futsal, now);     // futsal is now full (capacity 2)
        register(ctx, rahul, openMic, now);

        ctx.bookmarks().save(new Bookmark(ctx.bookmarks().nextId(), aisha.getUserId(), funding.getEventId(), now));
        ctx.bookmarks().save(new Bookmark(ctx.bookmarks().nextId(), aisha.getUserId(), panel.getEventId(), now));
        ctx.bookmarks().save(new Bookmark(ctx.bookmarks().nextId(), rahul.getUserId(), panel.getEventId(), now));

        ctx.reminders().save(new Reminder(ctx.reminders().nextId(), aisha.getUserId(), ml.getEventId(),
                now.plusMinutes(2), false, ReminderStatus.ACTIVE));

        for (Student s : new Student[]{aisha, rahul}) {
            ctx.notifications().save(new Notification(ctx.notifications().nextId(), s.getUserId(), "",
                    "Welcome to CampusCue, " + AppInfo.UNIVERSITY + "'s events hub! Browse club events, "
                            + "save the ones you like and set reminders.",
                    now, false, NotificationType.SYSTEM));
        }
        return true;
    }

    // ---------------------------------------------------------------- demo student body

    /** name, BITS-style ID used for the email, interests */
    private static final String[][] DEMO_STUDENTS = {
            {"Arjun Menon", "f20230011", "technical;ai;robotics"},
            {"Fatima Al Hashimi", "f20230017", "cultural;dance;literature"},
            {"Rohan Iyer", "f20230024", "music;cultural"},
            {"Zainab Siddiqui", "f20230031", "technical;career;entrepreneurship"},
            {"Karthik Raman", "f20230038", "sports;fitness"},
            {"Mariam Yousuf", "f20230045", "literature;drama;debate"},
            {"Aditya Sharma", "f20230052", "technical;coding;ai"},
            {"Sneha Pillai", "f20230059", "dance;music;cultural"},
            {"Omar Farooq", "f20230066", "entrepreneurship;career;finance"},
            {"Priya Nair", "f20230073", "technical;design;photography"},
            {"Yusuf Rahman", "f20230080", "sports;technical"},
            {"Ananya Krishnan", "f20230087", "music;literature"},
            {"Hamza Qureshi", "f20240012", "technical;robotics;electronics"},
            {"Diya Mehta", "f20240019", "design;photography;cultural"},
            {"Vikram Reddy", "f20240026", "career;technical"},
            {"Noor Al Mansoori", "f20240033", "cultural;environment;social"},
            {"Siddharth Rao", "f20240040", "coding;ai;technical"},
            {"Ayesha Malik", "f20240047", "debate;literature;career"},
            {"Rahul Nambiar", "f20240054", "sports;music"},
            {"Ishita Gupta", "f20240061", "dance;drama"},
            {"Abdullah Khan", "f20240068", "technical;entrepreneurship"},
            {"Meera Joshi", "f20240075", "environment;social;cultural"},
            {"Tanvi Kulkarni", "f20240082", "technical;design"},
            {"Ali Hassan", "f20240089", "sports;fitness;career"},
            {"Nikhil Varma", "f20240096", "music;photography"},
            {"Sara Abdulla", "f20240103", "literature;debate"},
            {"Varun Bhat", "f20240110", "robotics;electronics;technical"},
            {"Lakshmi Suresh", "f20240117", "cultural;dance"},
            {"Imran Sheikh", "f20240124", "finance;entrepreneurship"},
            {"Pooja Das", "f20240131", "ai;coding;career"},
            {"Kabir Malhotra", "f20250014", "music;drama;cultural"},
            {"Hiba Rashid", "f20250021", "technical;ai"},
            {"Aarav Patel", "f20250028", "sports;technical"},
            {"Riya Chatterjee", "f20250035", "photography;design;cultural"},
            {"Faisal Ahmed", "f20250042", "career;finance"},
            {"Neha Agarwal", "f20250049", "literature;environment"},
            {"Arnav Singh", "f20250056", "coding;robotics"},
            {"Layla Haddad", "f20250063", "dance;music"},
            {"Dhruv Kapoor", "f20250070", "sports;fitness"},
            {"Shreya Banerjee", "f20250077", "debate;drama;literature"},
            {"Mohammed Saleem", "f20250084", "technical;electronics"},
            {"Kavya Shetty", "f20250091", "cultural;social"},
            {"Rehan Mirza", "f20250098", "entrepreneurship;technical"},
            {"Anjali Menon", "f20250105", "music;dance"},
            {"Tariq Aziz", "f20250112", "sports;career"},
            {"Nandini Rao", "f20250119", "ai;design"},
            {"Ethan D'Souza", "f20250126", "photography;cultural;music"},
            {"Sana Kazmi", "f20250133", "environment;social;debate"},
    };

    /**
     * Adds a realistic student body and spreads their registrations over the
     * approved events, so the catalogue does not show "0 registered" everywhere.
     * Runs once per data folder (it checks for the first demo student), so it
     * also upgrades data folders created before it existed.
     *
     * @return true if demo students were added
     */
    public static boolean seedDemoActivity(AppContext ctx) throws DataAccessException {
        String marker = DEMO_STUDENTS[0][1] + EMAIL_DOMAIN;
        if (!ctx.users().findWhere(u -> u.getEmail().equalsIgnoreCase(marker)).isEmpty()) {
            return false;
        }
        LocalDateTime now = LocalDateTime.now(ctx.getClock()).withSecond(0).withNano(0);
        String hash = PasswordUtil.hash(STUDENT_PASSWORD);
        java.util.Random rnd = new java.util.Random(213L); // fixed seed: the same data on every machine

        List<Student> students = new ArrayList<>();
        for (String[] s : DEMO_STUDENTS) {
            Student st = new Student(ctx.users().nextId(), s[0], s[1] + EMAIL_DOMAIN, hash, true,
                    now.minusDays(20 + rnd.nextInt(200)));
            st.setInterests(s[2]);
            students.add(st);
        }
        List<User> toSave = new ArrayList<User>(students);
        // Added by hand, outside DEMO_STUDENTS, so she takes no part in the random registrations
        // below and the seeded data for everyone else stays exactly the same.
        toSave.add(new Student(ctx.users().nextId(), "Amitha Gadipelli", "f20250375" + EMAIL_DOMAIN, hash, true, now));
        ctx.users().saveAll(toSave);

        List<Registration> regs = new ArrayList<>();
        for (Event e : ctx.events().findAll()) {
            if (e.getStatus() != EventStatus.APPROVED || e.getCapacity() < 10) {
                continue; // tiny events (e.g. the futsal cup) keep their hand-made state
            }
            String eventId = e.getEventId();
            List<Registration> existing = ctx.registrations().findWhere(r -> r.getEventId().equals(eventId)
                    && r.getStatus() == RegistrationStatus.REGISTERED);
            // leave a few seats free so the event stays open for live demos
            int room = e.getCapacity() - existing.size() - 3;
            int wanted = (int) Math.round(Math.min(e.getCapacity(), students.size()) * (0.2 + 0.6 * rnd.nextDouble()));
            int count = Math.max(0, Math.min(room, wanted));
            List<Student> pool = new ArrayList<>(students);
            java.util.Collections.shuffle(pool, rnd);
            LocalDateTime from = e.getCreatedAt() == null ? now.minusDays(14) : e.getCreatedAt();
            LocalDateTime to = e.getRegistrationDeadline() != null && e.getRegistrationDeadline().isBefore(now)
                    ? e.getRegistrationDeadline() : now;
            long minutes = Math.max(1, java.time.Duration.between(from, to).toMinutes());
            for (int i = 0; i < count; i++) {
                LocalDateTime at = from.plusMinutes((long) (rnd.nextDouble() * minutes)).withSecond(0);
                regs.add(new Registration(ctx.registrations().nextId(), pool.get(i).getUserId(), eventId,
                        RegistrationStatus.REGISTERED, at.isAfter(now) ? now : at));
            }
        }
        ctx.registrations().saveAll(regs);
        return true;
    }

    /** Factory step for calendar rows: W = workshop, C = conference/talk, anything else = club event. */
    private static Event newEvent(AppContext ctx, String type, String extra1, String extra2, User organiser) {
        String id = ctx.events().nextId();
        switch (type) {
            case "W":
                Workshop w = new Workshop(id);
                w.setInstructor(extra1);
                w.setDuration(extra2);
                return w;
            case "C":
                Conference c = new Conference(id);
                c.setSpeaker(extra1);
                c.setConferenceType(extra2);
                return c;
            default:
                ClubEvent e = new ClubEvent(id);
                e.setClubName(clubNameOf(organiser));
                e.setActivityType(extra1);
                return e;
        }
    }

    /** Replaces {+N} / {-N} with the event date shifted by N days, formatted like "4 Feb". */
    public static String expandDates(String text, LocalDate date) {
        Matcher m = DATE_TOKEN.matcher(text);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            LocalDate d = date.plusDays(Integer.parseInt(m.group(1)));
            m.appendReplacement(sb, Matcher.quoteReplacement(d.format(SHORT_DATE)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String clubNameOf(User organiser) {
        return organiser instanceof ClubRepresentative ? ((ClubRepresentative) organiser).getClubName()
                : "Student Affairs";
    }

    private static void approve(Event e, User organiser, LocalDateTime now, List<Event> out) {
        submitted(e, organiser, now, EventStatus.APPROVED, out);
    }

    private static void submitted(Event e, User organiser, LocalDateTime now, EventStatus status, List<Event> out) {
        e.setOrganiserId(organiser.getUserId());
        e.setStatus(status);
        e.setCreatedAt(now);
        out.add(e);
    }

    private static Workshop workshop(AppContext ctx, String title, String category, String description,
                                     LocalDate date, String start, String end, String venue, int capacity,
                                     String instructor, String duration) {
        Workshop w = new Workshop(ctx.events().nextId());
        fill(w, title, category, description, date, start, end, venue, capacity);
        w.setInstructor(instructor);
        w.setDuration(duration);
        return w;
    }

    private static ClubEvent clubEvent(AppContext ctx, String title, String category, String description,
                                       LocalDate date, String start, String end, String venue, int capacity,
                                       User club, String activity) {
        ClubEvent c = new ClubEvent(ctx.events().nextId());
        fill(c, title, category, description, date, start, end, venue, capacity);
        c.setClubName(clubNameOf(club));
        c.setActivityType(activity);
        return c;
    }

    private static void fill(Event e, String title, String category, String description, LocalDate date,
                             String start, String end, String venue, int capacity) {
        e.setTitle(title);
        e.setCategory(category);
        e.setDescription(description);
        e.setDate(date);
        e.setStartTime(LocalTime.parse(start));
        e.setEndTime(LocalTime.parse(end));
        e.setVenue(venue);
        e.setCapacity(capacity);
        e.setRegistrationDeadline(LocalDateTime.of(date.minusDays(1), LocalTime.of(23, 59)));
    }

    private static void register(AppContext ctx, Student s, Event e, LocalDateTime now) throws DataAccessException {
        ctx.registrations().save(new Registration(ctx.registrations().nextId(), s.getUserId(), e.getEventId(),
                RegistrationStatus.REGISTERED, now));
    }
}
