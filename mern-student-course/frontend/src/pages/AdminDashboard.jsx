import { useState, useEffect } from 'react';
import { motion } from 'framer-motion';
import { Shield, Plus, Trash2, UserPlus, Settings, RefreshCcw } from 'lucide-react';
import api from '../utils/api';

const AdminDashboard = () => {
  const [courses, setCourses] = useState([]);
  const [faculty, setFaculty] = useState([]);
  const [newCourseName, setNewCourseName] = useState('');
  const [loading, setLoading] = useState(true);

  const fetchData = async () => {
    setLoading(true);
    try {
      const courseRes = await api.get('/courses');
      const facultyRes = await api.get('/admin/faculty');
      setCourses(courseRes.data);
      setFaculty(facultyRes.data);
    } catch (err) {
      console.error(err);
    }
    setLoading(false);
  };

  useEffect(() => {
    fetchData();
  }, []);

  const addCourse = async () => {
    if (!newCourseName) return;
    try {
      await api.post('/courses', { courseName: newCourseName });
      setNewCourseName('');
      fetchData();
    } catch (err) {
      alert('Failed to add course');
    }
  };

  const deleteCourse = async (id) => {
    if (!window.confirm('Are you sure you want to delete this course?')) return;
    try {
      await api.delete(`/courses/${id}`);
      fetchData();
    } catch (err) {
      alert('Failed to delete course');
    }
  };

  const assignFaculty = async (courseId, facultyId) => {
    try {
      await api.put(`/courses/${courseId}/faculty`, { facultyId });
      fetchData();
    } catch (err) {
      alert('Failed to assign faculty');
    }
  };

  if (loading) return <div className="flex justify-center items-center h-64"><RefreshCcw className="animate-spin text-indigo-500" size={40} /></div>;

  return (
    <div className="space-y-8">
      <header className="flex justify-between items-center bg-indigo-900 text-white p-8 rounded-2xl shadow-xl">
        <div>
          <div className="flex items-center gap-3 mb-2">
            <Shield size={32} className="text-indigo-300" />
            <h1 className="text-3xl font-bold">Admin Console</h1>
          </div>
          <p className="text-indigo-200">System-wide core management and oversight</p>
        </div>
        <div className="hidden md:block">
           <Settings size={48} className="opacity-20 rotate-45" />
        </div>
      </header>

      <div className="grid lg:grid-cols-3 gap-8">
        {/* Create Course */}
        <section className="bg-white dark:bg-slate-800 p-6 rounded-2xl shadow-sm border border-slate-100 dark:border-slate-700">
          <h2 className="text-xl font-bold mb-6 flex items-center gap-2">
            <Plus size={20} className="text-indigo-600" /> Create New Course
          </h2>
          <div className="space-y-4">
            <input 
              type="text" 
              placeholder="Enter course name..."
              className="w-full p-3 rounded-xl border dark:bg-slate-700 dark:border-slate-600"
              value={newCourseName}
              onChange={(e) => setNewCourseName(e.target.value)}
            />
            <button 
              onClick={addCourse}
              className="w-full bg-indigo-600 text-white py-3 rounded-xl font-bold hover:bg-indigo-700 shadow-lg shadow-indigo-200 dark:shadow-none transition"
            >
              Add Course
            </button>
          </div>
        </section>

        {/* Course Table */}
        <section className="lg:col-span-2 bg-white dark:bg-slate-800 p-6 rounded-2xl shadow-sm border border-slate-100 dark:border-slate-700">
           <h2 className="text-xl font-bold mb-6">Manage Courses & Faculty</h2>
           <div className="overflow-x-auto">
             <table className="w-full text-left">
               <thead>
                 <tr className="border-b dark:border-slate-700">
                   <th className="pb-4 font-bold text-slate-400 text-sm uppercase">Course Name</th>
                   <th className="pb-4 font-bold text-slate-400 text-sm uppercase">Assigned Faculty</th>
                   <th className="pb-4 font-bold text-slate-400 text-sm uppercase text-right">Actions</th>
                 </tr>
               </thead>
               <tbody className="divide-y dark:divide-slate-700">
                 {courses.map(course => (
                   <tr key={course._id} className="group">
                     <td className="py-4 font-semibold">{course.courseName}</td>
                     <td className="py-4">
                       <select 
                         className="p-1 rounded bg-slate-50 dark:bg-slate-700 border text-sm"
                         value={course.faculty_id?._id || ''}
                         onChange={(e) => assignFaculty(course._id, e.target.value)}
                       >
                         <option value="">Unassigned</option>
                         {faculty.map(f => <option key={f._id} value={f._id}>{f.username}</option>)}
                       </select>
                     </td>
                     <td className="py-4 text-right">
                       <button 
                        onClick={() => deleteCourse(course._id)}
                        className="text-red-400 hover:text-red-600 transition"
                       >
                         <Trash2 size={18} />
                       </button>
                     </td>
                   </tr>
                 ))}
               </tbody>
             </table>
           </div>
        </section>
      </div>
    </div>
  );
};

export default AdminDashboard;
