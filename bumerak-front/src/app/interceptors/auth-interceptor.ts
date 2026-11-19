import { HttpInterceptorFn } from '@angular/common/http';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const developmentApi = 'http://localhost:8080/';
  if (typeof location !== 'undefined' && location.hostname !== 'localhost'
      && location.hostname !== '127.0.0.1' && req.url.startsWith(developmentApi)) {
    req = req.clone({ url: req.url.substring(developmentApi.length - 1) });
  }
  const token = localStorage.getItem('token');
  if (token) {
    const cloned = req.clone({
      setHeaders: { Authorization: `Bearer ${token}` }
    });
    return next(cloned);
  }
  return next(req);
};
