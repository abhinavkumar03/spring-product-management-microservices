
import { BrowserRouter, Routes, Route } from 'react-router-dom'

import CustomerLayout from './layouts/CustomerLayout'
import AdminLayout from './layouts/AdminLayout'

import HomePage from './pages/customer/HomePage'
import AdminDashboard from './pages/admin/AdminDashboard'
import PlaceholderPage from './components/PlaceholderPage'

function App() {
    return (
        <BrowserRouter>
            <Routes>
                {/* Customer section */}
                <Route element={<CustomerLayout />}>
                    <Route path="/" element={<HomePage />} />

                    <Route
                        path="/products"
                        element={
                            <PlaceholderPage
                                title="Products"
                                description="Browse and explore available products."
                            />
                        }
                    />

                    <Route
                        path="/my-orders"
                        element={
                            <PlaceholderPage
                                title="My Orders"
                                description="View your order history and track orders."
                            />
                        }
                    />

                    <Route
                        path="/login"
                        element={
                            <PlaceholderPage
                                title="Login"
                                description="Sign in to your account."
                            />
                        }
                    />

                    <Route
                        path="/register"
                        element={
                            <PlaceholderPage
                                title="Register"
                                description="Create a new customer account."
                            />
                        }
                    />
                </Route>

                {/* Admin section */}
                <Route path="/admin" element={<AdminLayout />}>
                    <Route index element={<AdminDashboard />} />

                    <Route
                        path="products"
                        element={
                            <PlaceholderPage
                                title="Manage Products"
                                description="Create, update and manage products."
                            />
                        }
                    />

                    <Route
                        path="orders"
                        element={
                            <PlaceholderPage
                                title="Manage Orders"
                                description="View orders and update their status."
                            />
                        }
                    />

                    <Route
                        path="users"
                        element={
                            <PlaceholderPage
                                title="Manage Users"
                                description="View registered users."
                            />
                        }
                    />
                </Route>

                {/* Not found */}
                <Route
                    path="*"
                    element={
                        <PlaceholderPage
                            title="404 - Page Not Found"
                            description="The page you are looking for does not exist."
                        />
                    }
                />
            </Routes>
        </BrowserRouter>
    )
}

export default App
