<?php
/**
 *  —  Laravel Route 
 * 
 * : [HTTP, , ]
 *  {param} 
 */
return [
    ['GET',  '/',            'home'],
    ['GET',  '/post/{id}',   'show'],
    ['GET',  '/create',      'create'],
    ['POST', '/store',       'store'],
    ['GET',  '/delete/{id}', 'delete'],
    ['GET',  '/api/posts',   'apiPosts'],
];
