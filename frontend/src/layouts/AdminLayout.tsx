
import { NavLink, Outlet } from 'react-router-dom'

function AdminLayout() {
    const linkClass = ({ isActive }: { isActive: boolean }) =>
        `block rounded-lg px-4 py-3 text-sm font-medium transition ${
            isActive
                ? 'bg-blue-600 text-white'
                : 'text-slate-300 hover:bg-slate-800 hover:text-white'
        }`

    return (
        <div className="flex min-h-screen bg-slate-100">
            <aside className="w-64 shrink-0 bg-slate-950 p-5 text-white">
                <h1 className="mb-10 text-xl font-bold">
                    ProductHub Admin
                </h1>

                <nav className="space-y-2">
                    <NavLink to="/admin" end className={linkClass}>
                        Dashboard
                    </NavLink>

                    <NavLink to="/admin/products" className={linkClass}>
                        Products
                    </NavLink>

                    <NavLink to="/admin/orders" className={linkClass}>
                        Orders
                    </NavLink>

                    <NavLink to="/admin/users" className={linkClass}>
                        Users
                    </NavLink>
                </nav>
            </aside>

            <div className="min-w-0 flex-1">
                <header className="border-b border-slate-200 bg-white px-8 py-5">
                    <h2 className="text-lg font-semibold text-slate-800">
                        Administration
                    </h2>
                </header>

                <main className="p-8">
                    <Outlet />
                </main>
            </div>
        </div>
    )
}

export default AdminLayout
