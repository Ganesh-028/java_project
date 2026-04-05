import { Link, useNavigate } from 'react-router-dom';
import { LogOut, User, LayoutDashboard, GraduationCap } from 'lucide-react';

const Navbar = ({ user, logout }) => {
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <nav className="bg-white dark:bg-slate-800 shadow-sm border-b border-slate-200 dark:border-slate-700">
      <div className="container mx-auto px-4 py-3 flex justify-between items-center">
        <Link to="/" className="flex items-center gap-2 text-xl font-bold text-indigo-600 dark:text-indigo-400">
          <GraduationCap size={32} />
          <span>EduPortal</span>
        </Link>
        <div className="flex items-center gap-6">
          {user ? (
            <>
              <div className="flex items-center gap-2 text-slate-600 dark:text-slate-300">
                <User size={20} />
                <span className="font-medium">{user.username}</span>
                <span className="text-xs px-2 py-0.5 bg-slate-100 dark:bg-slate-700 rounded-full uppercase tracking-wider">{user.role}</span>
              </div>
              <button 
                onClick={handleLogout}
                className="flex items-center gap-2 text-red-500 hover:text-red-600 font-medium transition-colors"
                title="Logout"
              >
                <LogOut size={20} />
              </button>
            </>
          ) : (
            <div className="flex gap-4">
              <Link to="/login" className="text-slate-600 dark:text-slate-300 hover:text-indigo-600 dark:hover:text-indigo-400 font-medium transition-colors">Login</Link>
              <Link to="/register" className="bg-indigo-600 hover:bg-indigo-700 text-white px-4 py-2 rounded-lg font-medium transition-colors shadow-sm">Register</Link>
            </div>
          )}
        </div>
      </div>
    </nav>
  );
};

export default Navbar;
