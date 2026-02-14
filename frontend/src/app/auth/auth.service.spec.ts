import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { Router } from '@angular/router';
import { AuthService } from './auth.service';
import { environment } from '../../environments/environment';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  let router: jasmine.SpyObj<Router>;

  beforeEach(() => {
    router = jasmine.createSpyObj('Router', ['navigate']);
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [AuthService, { provide: Router, useValue: router }],
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
    localStorage.clear();
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('getStoredToken returns null when no token stored', () => {
    expect(service.getStoredToken()).toBeNull();
  });

  it('login posts to /api/auth/login and stores token on success', () => {
    const response = { token: 'jwt-123', username: 'alice', role: 'VIEWER' as const };
    service.login('alice', 'pass123').subscribe();

    const req = httpMock.expectOne(`${environment.apiUrl}/api/auth/login`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ username: 'alice', password: 'pass123' });
    req.flush(response);

    expect(service.getStoredToken()).toBe('jwt-123');
    expect(router.navigate).toHaveBeenCalledWith(['/']);
  });

  it('logout clears storage and navigates to login', () => {
    localStorage.setItem('auth_token', 'x');
    service.logout();
    expect(service.getStoredToken()).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });
});
