export default [
  {
    context: ['/api'],
    target: 'http://localhost:8080',
    secure: false,
    logLevel: 'debug',
  },
  {
    context: ['/game-ws'],
    target: 'http://localhost:8080',
    secure: false,
    ws: true,
    logLevel: 'debug',
  },
];
