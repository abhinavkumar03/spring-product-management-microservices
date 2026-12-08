
function AdminDashboard() {
    return (
        <div>
            <h1 className="text-2xl font-bold text-slate-900">
                Dashboard
            </h1>

            <p className="mt-2 text-slate-600">
                Welcome to the ProductHub administration panel.
            </p>

            <div className="mt-8 grid gap-6 md:grid-cols-3">
                <div className="rounded-xl bg-white p-6 shadow-sm">
                    <p className="text-sm text-slate-500">Products</p>
                    <h2 className="mt-2 text-3xl font-bold text-slate-900">
                        --
                    </h2>
                </div>

                <div className="rounded-xl bg-white p-6 shadow-sm">
                    <p className="text-sm text-slate-500">Orders</p>
                    <h2 className="mt-2 text-3xl font-bold text-slate-900">
                        --
                    </h2>
                </div>

                <div className="rounded-xl bg-white p-6 shadow-sm">
                    <p className="text-sm text-slate-500">Users</p>
                    <h2 className="mt-2 text-3xl font-bold text-slate-900">
                        --
                    </h2>
                </div>
            </div>
        </div>
    )
}

export default AdminDashboard
