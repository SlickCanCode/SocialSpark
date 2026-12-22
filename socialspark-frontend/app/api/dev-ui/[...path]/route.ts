import { mockUiResponse } from '@/lib/mocks/dev-ui';

type Context = { params: Promise<{ path: string[] }> };

async function handle(request: Request, { params }: Context) {
  if (process.env.NODE_ENV !== 'development' || process.env.SOCIALSPARK_TEST_DATA !== '1') {
    return new Response(null, { status: 404 });
  }

  return mockUiResponse(request, (await params).path.join('/'));
}

export { handle as GET, handle as POST, handle as PUT };
