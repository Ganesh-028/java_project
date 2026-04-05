require('dotenv').config();
const express = require('express');
const mongoose = require('mongoose');
const cors = require('cors');
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');

const User = require('./models/User');
const Course = require('./models/Course');
const Enrollment = require('./models/Enrollment');

const app = express();
app.use(cors());
app.use(express.json());

const PORT = process.env.PORT || 5000;
const JWT_SECRET = process.env.JWT_SECRET || 'secret';

mongoose.connect(process.env.MONGODB_URI)
    .then(() => console.log('Connected to MongoDB'))
    .catch(err => console.error('MongoDB connection error:', err));

// --- Middleware ---
const authenticateToken = (req, res, next) => {
    const authHeader = req.headers['authorization'];
    const token = authHeader && authHeader.split(' ')[1];
    if (!token) return res.status(401).json({ message: 'Token required' });

    jwt.verify(token, JWT_SECRET, (err, user) => {
        if (err) return res.status(403).json({ message: 'Invalid token' });
        req.user = user;
        next();
    });
};

// --- Auth Routes ---
app.post('/api/auth/register', async (req, res) => {
    try {
        const { username, password, role } = req.body;
        const hashedPassword = await bcrypt.hash(password, 10);
        const user = new User({ username, password: hashedPassword, role });
        await user.save();
        res.status(201).json({ message: 'User registered' });
    } catch (err) {
        res.status(400).json({ message: 'Registration failed', error: err.message });
    }
});

app.post('/api/auth/login', async (req, res) => {
    const { username, password } = req.body;
    const user = await User.findOne({ username });
    if (!user || !(await bcrypt.compare(password, user.password))) {
        return res.status(401).json({ message: 'Invalid credentials' });
    }
    const token = jwt.sign({ id: user._id, role: user.role, username: user.username }, JWT_SECRET);
    res.json({ token, role: user.role, username: user.username });
});

// --- Course Routes ---
app.get('/api/courses', async (req, res) => {
    const courses = await Course.find().populate('faculty_id', 'username');
    res.json(courses);
});

app.post('/api/courses', authenticateToken, async (req, res) => {
    if (req.user.role !== 'admin') return res.status(403).send('Forbidden');
    try {
        const { courseName } = req.body;
        const course = new Course({ courseName });
        await course.save();
        res.status(201).json(course);
    } catch (err) {
        res.status(400).json({ message: 'Failed to create course', error: err.message });
    }
});

app.delete('/api/courses/:id', authenticateToken, async (req, res) => {
    if (req.user.role !== 'admin') return res.status(403).send('Forbidden');
    await Course.findByIdAndDelete(req.params.id);
    res.json({ message: 'Course deleted' });
});

// --- Enrollment Routes ---
app.get('/api/student/courses', authenticateToken, async (req, res) => {
    const enrollments = await Enrollment.find({ student_id: req.user.id }).populate('course_id');
    res.json(enrollments.map(e => e.course_id));
});

app.post('/api/student/enroll', authenticateToken, async (req, res) => {
    try {
        const { courseId } = req.body;
        const enrollment = new Enrollment({ student_id: req.user.id, course_id: courseId });
        await enrollment.save();
        res.status(201).json({ message: 'Enrolled successfully' });
    } catch (err) {
        res.status(400).json({ message: 'Enrollment failed', error: err.message });
    }
});

// --- Faculty Routes ---
app.get('/api/faculty/courses', authenticateToken, async (req, res) => {
    const courses = await Course.find({ faculty_id: req.user.id });
    res.json(courses);
});

app.get('/api/faculty/course-students/:courseId', authenticateToken, async (req, res) => {
    const students = await Enrollment.find({ course_id: req.params.courseId }).populate('student_id', 'username');
    res.json(students.map(s => s.student_id));
});

// Admin assigning faculty
app.put('/api/courses/:courseId/faculty', authenticateToken, async (req, res) => {
    if (req.user.role !== 'admin') return res.status(403).send('Forbidden');
    const { facultyId } = req.body;
    const course = await Course.findByIdAndUpdate(req.params.courseId, { faculty_id: facultyId }, { new: true });
    res.json(course);
});

// Get all faculty for admin
app.get('/api/admin/faculty', authenticateToken, async (req, res) => {
    if (req.user.role !== 'admin') return res.status(403).send('Forbidden');
    const faculty = await User.find({ role: 'faculty' }, 'username _id');
    res.json(faculty);
});

// Get all students for admin
app.get('/api/admin/students', authenticateToken, async (req, res) => {
    if (req.user.role !== 'admin') return res.status(403).send('Forbidden');
    const students = await User.find({ role: 'student' }, 'username _id');
    res.json(students);
});

app.listen(PORT, () => console.log(`Server running on port ${PORT}`));
