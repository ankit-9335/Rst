import React from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import * as z from 'zod';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../hooks/useAuth';
import { Input, Button } from '../../components/ui';

const registerSchema = z.object({
  firstName: z.string().min(2),
  lastName: z.string().min(2),
  email: z.string().email(),
  phone: z.string().min(10),
  password: z.string().min(6),
  confirmPassword: z.string()
}).refine(data => data.password === data.confirmPassword, {
  message: "Passwords don't match",
  path: ["confirmPassword"]
});

export const RegisterPage: React.FC = () => {
  const { register: registerUser } = useAuth();
  const navigate = useNavigate();
  const { register, handleSubmit, formState: { errors, isSubmitting } } = useForm({
    resolver: zodResolver(registerSchema),
  });

  const onSubmit = async (data: any) => {
    try {
      await registerUser(data);
      navigate('/');
    } catch (error) {
      console.error(error);
    }
  };

  return (
    <div className="max-w-md mx-auto mt-12 bg-surface p-8 rounded-lg shadow">
      <h2 className="text-2xl font-bold mb-6 text-center">Create an Account</h2>
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <div className="flex gap-4">
          <Input label="First Name" {...register('firstName')} error={errors.firstName?.message as string} />
          <Input label="Last Name" {...register('lastName')} error={errors.lastName?.message as string} />
        </div>
        <Input label="Email" type="email" {...register('email')} error={errors.email?.message as string} />
        <Input label="Phone" {...register('phone')} error={errors.phone?.message as string} />
        <Input label="Password" type="password" {...register('password')} error={errors.password?.message as string} />
        <Input label="Confirm Password" type="password" {...register('confirmPassword')} error={errors.confirmPassword?.message as string} />
        <Button type="submit" fullWidth isLoading={isSubmitting}>Register</Button>
      </form>
      <div className="mt-4 text-center">
        <Link to="/login" className="text-primary hover:underline">Already have an account? Login</Link>
      </div>
    </div>
  );
};
