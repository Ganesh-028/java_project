import { useState, useEffect } from 'react';
import { motion } from 'framer-motion';
import { BookOpen, CheckCircle, PlusCircle, RefreshCcw } from 'lucide-react';
import api from '../utils/api';

const StudentDashboard = () => {
  const [availableCourses, setAvailableCourses] = useState([]);
  const [myCourses, setMyCourses] = useState([]);
  const [loading, setLoading] = useState(true);

  const fetchData = async () => {
    setLoading(true);
    try {
      const allRes = await api.get('/courses');
      const myRes = await api.get('/student/courses');
      setMyCourses(myRes.data);
      // Filter out already enrolled
      const myIds = myRes.data.map(c => c._id);
      setAvailableCourses(allRes.data.filter(c => !myIds.includes(c._id)));
    } catch (err) {
      console.error(err);
    }
    setLoading(false);
  };

  useEffect(() => {
    fetchData();
  }, []);

  const enroll = async (courseId) => {
    try {
      await api.post('/student/enroll', { courseId });
      fetchData();
    } catch (err) {
      alert('Enrollment failed');
    }
  };

  if (loading) return <div className="flex justify-center items-center h-64"><RefreshCcw className="animate-spin text-indigo-500" size={40} /></div>;

  return (
    <div className="space-y-8">
      <header className="flex justify-between items-center bg-white dark:bg-slate-800 p-6 rounded-2xl shadow-sm">
        <div>
          <h1 className="text-3xl font-bold text-slate-800 dark:text-white">Student Dashboard</h1>
          <p className="text-slate-500 dark:text-slate-400">Manage your course enrollments and progress</p>
        </div>
        <button onClick={fetchData} className="p-2 hover:bg-slate-100 dark:hover:bg-slate-700 rounded-full transition-colors">
          <RefreshCcw size={24} className="text-slate-600 dark:text-slate-300" />
        </button>
      </header>

      <div className="grid lg:grid-cols-2 gap-8">
        {/* Available Courses */}
        <section className="bg-white dark:bg-slate-800 p-6 rounded-2xl shadow-sm border border-slate-100 dark:border-slate-700">
          <div className="flex items-center gap-2 mb-6 text-indigo-600 dark:text-indigo-400">
            <PlusCircle size={24} />
            <h2 className="text-xl font-bold">Available Courses</h2>
          </div>
          <div className="space-y-4">
            {availableCourses.length === 0 ? <p className="text-slate-400 text-center py-8">No new courses available.</p> : 
              availableCourses.map(course => (
                <motion.div 
                  key={course._id}
                  initial={{ opacity: 0, x: -10 }}
                  animate={{ opacity: 1, x: 0 }}
                  className="flex justify-between items-center p-4 bg-slate-50 dark:bg-slate-700/50 rounded-xl hover:bg-slate-100 dark:hover:bg-slate-700 transition-colors"
                >
                  <div>
                    <h3 className="font-bold text-slate-800 dark:text-white">{course.courseName}</h3>
                    <p className="text-sm text-slate-500">Faculty: {course.faculty_id?.username || 'TBA'}</p>
                  </div>
                  <button 
                    onClick={() => enroll(course._id)}
                    className="bg-indigo-600 hover:bg-indigo-700 text-white px-4 py-2 rounded-lg text-sm font-semibold transition-colors"
                  >
                    Enroll Now
                  </button>
                </motion.div>
              ))
            }
          </div>
        </section>

        {/* My Courses */}
        <section className="bg-white dark:bg-slate-800 p-6 rounded-2xl shadow-sm border border-slate-100 dark:border-slate-700">
          <div className="flex items-center gap-2 mb-6 text-emerald-600 dark:text-emerald-400">
            <CheckCircle size={24} />
            <h2 className="text-xl font-bold">My Enrollments</h2>
          </div>
          <div className="space-y-4">
            {myCourses.length === 0 ? <p className="text-slate-400 text-center py-8">You haven't enrolled in any courses yet.</p> :
              myCourses.map(course => (
                <motion.div 
                  key={course._id}
                  initial={{ opacity: 0, x: 10 }}
                  animate={{ opacity: 1, x: 0 }}
                  className="flex items-center gap-4 p-4 bg-emerald-50/50 dark:bg-emerald-900/10 rounded-xl border border-emerald-100 dark:border-emerald-900/30"
                >
                  <div className="bg-emerald-100 dark:bg-emerald-900/30 p-3 rounded-lg text-emerald-600 dark:text-emerald-400">
                    <BookOpen size={20} />
                  </div>
                  <div>
                    <h3 className="font-bold text-slate-800 dark:text-white">{course.courseName}</h3>
                    <p className="text-sm text-slate-500">Status: Enrolled</p>
                  </div>
                </motion.div>
              ))
            }
          </div>
        </section>
      </div>
    </div>
  );
};

export default StudentDashboard;
