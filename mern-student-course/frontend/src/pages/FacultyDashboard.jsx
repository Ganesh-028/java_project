import { useState, useEffect } from 'react';
import { motion } from 'framer-motion';
import { Users, Book, Info, Plus, UserMinus, RefreshCcw } from 'lucide-react';
import api from '../utils/api';

const FacultyDashboard = () => {
  const [courses, setCourses] = useState([]);
  const [selectedCourse, setSelectedCourse] = useState(null);
  const [students, setStudents] = useState([]);
  const [allStudents, setAllStudents] = useState([]);
  const [targetStudent, setTargetStudent] = useState('');
  const [loading, setLoading] = useState(true);

  const fetchData = async () => {
    setLoading(true);
    try {
      const res = await api.get('/faculty/courses');
      setCourses(res.data);
      const studentRes = await api.get('/admin/students'); // Faculty should ideally have a filtered student search
      setAllStudents(studentRes.data);
    } catch (err) {
      console.error(err);
    }
    setLoading(false);
  };

  useEffect(() => {
    fetchData();
  }, []);

  const fetchCourseStudents = async (courseId) => {
    try {
      const res = await api.get(`/faculty/course-students/${courseId}`);
      setStudents(res.data);
    } catch (err) {
      console.error(err);
    }
  };

  const handleCourseSelect = (course) => {
    setSelectedCourse(course);
    fetchCourseStudents(course._id);
  };

  const addStudent = async () => {
    if (!selectedCourse || !targetStudent) return;
    try {
      // In the backend we used the same enroll route for convenience, but restricted
      // In a real app we might have a specific faculty-add route
      await api.post('/student/enroll', { courseId: selectedCourse._id, studentId: targetStudent }); 
      fetchCourseStudents(selectedCourse._id);
    } catch (err) {
      alert('Could not add student');
    }
  };

  if (loading) return <div className="flex justify-center items-center h-64"><RefreshCcw className="animate-spin text-indigo-500" size={40} /></div>;

  return (
    <div className="space-y-8">
      <header className="bg-white dark:bg-slate-800 p-6 rounded-2xl shadow-sm">
        <h1 className="text-3xl font-bold text-slate-800 dark:text-white">Faculty Portal</h1>
        <p className="text-slate-500 dark:text-slate-400">Manage your students and courses</p>
      </header>

      <div className="grid lg:grid-cols-3 gap-8">
        {/* Course List */}
        <div className="bg-white dark:bg-slate-800 p-6 rounded-2xl shadow-sm border border-slate-100 dark:border-slate-700">
          <h2 className="text-xl font-bold mb-4 flex items-center gap-2">
            <Book size={20} className="text-indigo-600" /> Your Courses
          </h2>
          <div className="space-y-2">
            {courses.map(course => (
              <button 
                key={course._id}
                onClick={() => handleCourseSelect(course)}
                className={`w-full text-left p-4 rounded-xl transition-all ${selectedCourse?._id === course._id ? 'bg-indigo-600 text-white shadow-lg' : 'bg-slate-50 dark:bg-slate-700 text-slate-700 dark:text-slate-200 hover:bg-slate-100'}`}
              >
                {course.courseName}
              </button>
            ))}
          </div>
        </div>

        {/* Student Management */}
        <div className="lg:col-span-2 space-y-8">
          {selectedCourse ? (
            <motion.div 
              initial={{ opacity: 0, y: 10 }}
              animate={{ opacity: 1, y: 0 }}
              className="bg-white dark:bg-slate-800 p-6 rounded-2xl shadow-sm border border-slate-100 dark:border-slate-700"
            >
              <div className="flex justify-between items-start mb-6">
                <div>
                  <h2 className="text-2xl font-bold text-slate-800 dark:text-white">{selectedCourse.courseName}</h2>
                  <p className="text-slate-500">Students enrolled: {students.length}</p>
                </div>
                <div className="flex gap-2">
                   {/* Add Student Logic */}
                </div>
              </div>

              <div className="grid md:grid-cols-2 gap-8">
                <div>
                  <h3 className="text-sm font-bold uppercase tracking-wider text-slate-400 mb-4">Enrolled Students</h3>
                  <div className="space-y-2">
                    {students.map(student => (
                      <div key={student._id} className="flex justify-between items-center p-3 bg-slate-50 dark:bg-slate-700 rounded-lg">
                        <span className="font-medium">{student.username}</span>
                        <button className="text-red-400 hover:text-red-500"><UserMinus size={18}/></button>
                      </div>
                    ))}
                    {students.length === 0 && <p className="text-slate-400 italic">No students yet.</p>}
                  </div>
                </div>

                <div className="bg-slate-50 dark:bg-slate-900/50 p-6 rounded-2xl">
                  <h3 className="text-sm font-bold uppercase tracking-wider text-slate-400 mb-4">Quick Actions</h3>
                  <div className="space-y-4">
                    <div>
                      <label className="block text-xs font-bold mb-1">Add Student to Course</label>
                      <select 
                        className="w-full p-2 rounded-lg border dark:bg-slate-800 dark:border-slate-600"
                        onChange={(e) => setTargetStudent(e.target.value)}
                      >
                        <option value="">Select Student</option>
                        {allStudents.map(s => <option key={s._id} value={s._id}>{s.username}</option>)}
                      </select>
                    </div>
                    <button 
                      onClick={addStudent}
                      className="w-full flex items-center justify-center gap-2 bg-indigo-600 text-white py-2 rounded-lg font-bold hover:bg-indigo-700 transition"
                    >
                      <Plus size={18} /> Add to Course
                    </button>
                  </div>
                </div>
              </div>
            </motion.div>
          ) : (
            <div className="h-full flex flex-col items-center justify-center bg-slate-50 dark:bg-slate-800/50 rounded-2xl border-2 border-dashed border-slate-200 dark:border-slate-700 p-12 text-center">
              <Info size={48} className="text-slate-300 mb-4" />
              <h2 className="text-xl font-bold text-slate-400">Select a course to view details</h2>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default FacultyDashboard;
