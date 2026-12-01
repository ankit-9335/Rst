import React from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import * as z from 'zod';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { Input, Button } from '../../components/ui';
import { Role } from '../../types';

const loginSchema = z.object({
  email: z.string().trim().email(),
  password: z.string().min(6),
});

export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const navigate = useNavigate();
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(loginSchema),
  });

  const onSubmit = async (data: any) => {
    try {
      const loggedInUser = await login(data);
      const role = loggedInUser?.role;
      if (role === Role.ADMIN) {
        navigate('/admin/dashboard');
      } else if (role === Role.OWNER) {
        navigate('/owner/dashboard');
      } else if (role === Role.DELIVERY_PARTNER) {
        navigate('/delivery/dashboard');
      } else if (role === Role.STAFF) {
        navigate('/staff/dashboard');
      } else {
        navigate('/menu');
      }
    } catch (error) {
      console.error(error);
    }
  };

  return (
    <div className="max-w-md mx-auto mt-12 bg-surface p-8 rounded-xl shadow-md border border-border">
      <h2 className="text-2xl font-bold mb-6 text-center text-text-primary">Login to Dalchini</h2>
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <Input label="Email" {...register('email')} error={errors.email?.message as string} />
        <Input label="Password" type="password" {...register('password')} error={errors.password?.message as string} />
        <Button type="submit" fullWidth isLoading={isSubmitting}>Login</Button>
      </form>
      <div className="mt-4 text-center">
        <Link to="/register" className="text-primary hover:underline text-sm">Don't have an account? Register</Link>
      </div>
    </div>
  );
};
