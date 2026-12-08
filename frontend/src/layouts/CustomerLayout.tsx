
import { NavLink, Outlet } from 'react-router-dom'

function CustomerLayout() {
    const linkClass = ({ isActive }: { isActive: boolean }) =>
        `text-sm font-medium transition ${
            isActive
                ? 'text-blue-600'
                : 'text-slate-600 hover:text-blue-600'
        }`

    return (
        <div className="min-h-screen bg-slate-50">
            <header className="border-b border-slate-200 bg-white">
                <nav className="mx-auto flex max-w-7xl items-center justify-between px-6 py-4">
                    <NavLink to="/" className="text-xl font-bold text-blue-600">
                        ProductHub
                    </NavLink>

                    <div className="flex items-center gap-6">
                        <NavLink to="/" className={linkClass}>
                            Home
                        </NavLink>

                        <NavLink to="/products" className={linkClass}>
                            Products
                        </NavLink>

                        <NavLink to="/my-orders" className={linkClass}>
                            My Orders
                        </NavLink>

                        <NavLink
                            to="/login"
                            className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
                        >
                            Login
                        </NavLink>
                    </div>
                </nav>
            </header>

            <Outlet />

            <footer className="mt-12 border-t border-slate-200 bg-white px-6 py-6 text-center text-sm text-slate-500">
                ProductHub — Product Management System
            </footer>
        </div>
    )
}

export default CustomerLayout
