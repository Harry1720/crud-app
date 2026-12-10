import { Component, EventEmitter, Input, OnChanges, Output, SimpleChanges } from '@angular/core';
import {
  AbstractControl,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { UpdateUserRequest, User, UserRole } from '../../../../core/models';

const nonBlankValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value = control.value as string;
  return value.trim() ? null : { required: true };
};

const pastDateValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value = control.value as string;
  if (!value) return null;

  const selectedDate = new Date(`${value}T00:00:00`);
  if (Number.isNaN(selectedDate.getTime())) return { invalidDate: true };

  const today = new Date();
  today.setHours(0, 0, 0, 0);
  return selectedDate < today ? null : { pastDate: true };
};

@Component({
  imports: [ReactiveFormsModule],
  selector: 'app-user-form',
  styleUrl: './user-form.scss',
  templateUrl: './user-form.html',
})

export class UserForm implements OnChanges {
  @Input() user: User | null = null;
  @Input() saving = false;
  @Output() userUpdated = new EventEmitter<User>();

  readonly userForm = new FormGroup({
    firstName: new FormControl('', {
      nonNullable: true,
      validators: [nonBlankValidator, Validators.maxLength(50)],
    }),
    lastName: new FormControl('', {
      nonNullable: true,
      validators: [nonBlankValidator, Validators.maxLength(50)],
    }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.email, Validators.maxLength(100)],
    }),
    phoneNumber: new FormControl('', {
      nonNullable: true,
      validators: [Validators.pattern(/^(?:0[35789]\d{8}|\+84[35789]\d{8})$/)],
    }),
    dateOfBirth: new FormControl('', {
      nonNullable: true,
      validators: [pastDateValidator],
    }),
    gender: new FormControl('', {
      nonNullable: true,
      validators: [Validators.pattern(/^(?:FEMALE|MALE|OTHER)?$/)],
    }),
    role: new FormControl<UserRole>('CUSTOMER', { nonNullable: true }),
  });

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['user']) {
      this.userForm.reset({
        firstName: this.user?.firstName ?? '',
        lastName: this.user?.lastName ?? '',
        email: this.user?.email ?? '',
        phoneNumber: this.user?.phoneNumber ?? '',
        dateOfBirth: this.user?.dateOfBirth ?? '',
        gender: this.user?.gender ?? '',
        role: this.isAssignableRole(this.user?.role) ? this.user.role : 'CUSTOMER',
      });
    }

    if (
      this.isAssignableRole(this.user?.role) &&
      !this.saving
    ) {
      this.userForm.controls.role.enable({ emitEvent: false });
    } else {
      this.userForm.controls.role.disable({ emitEvent: false });
    }
  }

  submitUpdate(): void {
    if (!this.user?.id) return;

    if (this.userForm.invalid) {
      this.userForm.markAllAsTouched();
      return;
    }

    const values = this.userForm.getRawValue();
    const request: UpdateUserRequest = {
      firstName: values.firstName.trim(),
      lastName: values.lastName.trim(),
      email: values.email.trim(),
      phoneNumber: values.phoneNumber.trim() || undefined,
      dateOfBirth: values.dateOfBirth || undefined,
      gender: values.gender || undefined,
    };

    this.userUpdated.emit({ ...this.user, ...request, role: values.role });
  }

  private isAssignableRole(role: User['role']): role is UserRole {
    return role === 'CUSTOMER' || role === 'MAKER' || role === 'CHECKER';
  }
}
