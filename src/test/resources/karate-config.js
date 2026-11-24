function fn() {
  var Config = Java.type('config.Config');
  karate.configure('connectTimeout', 10000);
  karate.configure('readTimeout', 30000);
  karate.configure('headers', { Accept: 'application/json' });
  return { apiUrl: Config.apiUrl() };
}